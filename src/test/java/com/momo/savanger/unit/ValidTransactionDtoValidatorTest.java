package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.constraints.ValidTransactionDtoValidator;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ValidTransactionDtoValidatorTest {

    @Mock
    private TagService tagService;

    @Mock
    private CategoryService categoryService;

    @Mock
    private ConstraintValidatorContext context;

    @Mock
    private ConstraintViolationBuilder violationBuilder;

    @Mock
    private NodeBuilderCustomizableContext nodeBuilder;

    @InjectMocks
    private ValidTransactionDtoValidator validator;

    private Category expenseCategory;
    private Category generalCategory;

    @BeforeEach
    void setUp() {
        lenient().when(this.context.buildConstraintViolationWithTemplate(anyString()))
                .thenReturn(this.violationBuilder);
        lenient().when(this.violationBuilder.addPropertyNode(anyString()))
                .thenReturn(this.nodeBuilder);
        lenient().when(this.nodeBuilder.addConstraintViolation())
                .thenReturn(this.context);

        this.expenseCategory = new Category();
        this.expenseCategory.setId(10L);
        this.expenseCategory.setBudgetId(1L);
        this.expenseCategory.setTransactionType(TransactionType.EXPENSE);

        this.generalCategory = new Category();
        this.generalCategory.setId(20L);
        this.generalCategory.setBudgetId(1L);
        this.generalCategory.setTransactionType(null);
    }

    @Test
    public void testIsValid_matchingCategoryAndTagTypesAndCategories_returnsTrue() {
        Tag scopedTag = new Tag();
        scopedTag.setId(100L);
        scopedTag.setBudgetId(1L);
        scopedTag.setTransactionType(TransactionType.EXPENSE);
        scopedTag.setCategories(List.of(this.expenseCategory));

        Tag globalTag = new Tag();
        globalTag.setId(101L);
        globalTag.setBudgetId(1L);
        globalTag.setTransactionType(null);
        globalTag.setCategories(List.of());

        CreateTransactionDto dto = new CreateTransactionDto();
        dto.setBudgetId(1L);
        dto.setCategoryId(10L);
        dto.setType(TransactionType.EXPENSE);
        dto.setTagIds(List.of(100L, 101L));

        when(this.categoryService.findByIdAndBudgetId(10L, 1L))
                .thenReturn(Optional.of(this.expenseCategory));
        when(this.tagService.findByBudgetAndIdContainingFetchCategories(List.of(100L, 101L), 1L))
                .thenReturn(List.of(scopedTag, globalTag));

        assertTrue(this.validator.isValid(dto, this.context));
    }

    @Test
    public void testIsValid_categoryTransactionTypeMismatch_returnsFalse() {
        CreateTransactionDto dto = new CreateTransactionDto();
        dto.setBudgetId(1L);
        dto.setCategoryId(10L);
        dto.setType(TransactionType.INCOME);

        when(this.categoryService.findByIdAndBudgetId(10L, 1L))
                .thenReturn(Optional.of(this.expenseCategory));

        assertFalse(this.validator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("categoryId");
    }

    @Test
    public void testIsValid_tagTransactionTypeMismatch_returnsFalse() {
        Tag incomeTag = new Tag();
        incomeTag.setId(100L);
        incomeTag.setBudgetId(1L);
        incomeTag.setTransactionType(TransactionType.INCOME);
        incomeTag.setCategories(List.of());

        CreateTransactionDto dto = new CreateTransactionDto();
        dto.setBudgetId(1L);
        dto.setCategoryId(20L);
        dto.setType(TransactionType.EXPENSE);
        dto.setTagIds(List.of(100L));

        when(this.categoryService.findByIdAndBudgetId(20L, 1L))
                .thenReturn(Optional.of(this.generalCategory));
        when(this.tagService.findByBudgetAndIdContainingFetchCategories(List.of(100L), 1L))
                .thenReturn(List.of(incomeTag));

        assertFalse(this.validator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("tagIds");
    }

    @Test
    public void testIsValid_tagRestrictedToDifferentCategory_returnsFalse() {
        Tag restrictedTag = new Tag();
        restrictedTag.setId(100L);
        restrictedTag.setBudgetId(1L);
        restrictedTag.setTransactionType(null);
        restrictedTag.setCategories(List.of(this.expenseCategory));

        CreateTransactionDto dto = new CreateTransactionDto();
        dto.setBudgetId(1L);
        dto.setCategoryId(20L);
        dto.setType(TransactionType.EXPENSE);
        dto.setTagIds(List.of(100L));

        when(this.categoryService.findByIdAndBudgetId(20L, 1L))
                .thenReturn(Optional.of(this.generalCategory));
        when(this.tagService.findByBudgetAndIdContainingFetchCategories(List.of(100L), 1L))
                .thenReturn(List.of(restrictedTag));

        assertFalse(this.validator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("tagIds");
    }
}
