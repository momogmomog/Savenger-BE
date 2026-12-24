package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.tag.CreateTagDto;
import com.momo.savanger.api.tag.constraints.ValidTagCategoriesValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ValidTagCategoriesValidatorTest {

    @Mock
    private CategoryService categoryService;

    @Mock
    private ConstraintValidatorContext context;

    @Mock
    private ConstraintViolationBuilder violationBuilder;

    @Mock
    private NodeBuilderCustomizableContext nodeBuilder;

    @InjectMocks
    private ValidTagCategoriesValidator validator;

    @BeforeEach
    void setUp() {
        lenient().when(this.context.buildConstraintViolationWithTemplate(anyString()))
                .thenReturn(this.violationBuilder);
        lenient().when(this.violationBuilder.addPropertyNode(anyString()))
                .thenReturn(this.nodeBuilder);
        lenient().when(this.nodeBuilder.addConstraintViolation())
                .thenReturn(this.context);
    }

    @Test
    public void testIsValid_emptyCategoryIds_returnsTrue() {
        CreateTagDto dto = new CreateTagDto();
        dto.setBudgetId(1L);
        dto.setCategoryIds(List.of());

        assertTrue(this.validator.isValid(dto, this.context));
    }

    @Test
    public void testIsValid_allCategoriesBelongToBudget_returnsTrue() {
        Category cat = new Category();
        cat.setId(10L);
        cat.setBudgetId(1L);

        CreateTagDto dto = new CreateTagDto();
        dto.setBudgetId(1L);
        dto.setCategoryIds(List.of(10L));

        when(this.categoryService.findAll(1L, List.of(10L))).thenReturn(List.of(cat));

        assertTrue(this.validator.isValid(dto, this.context));
    }

    @Test
    public void testIsValid_categoryNotInBudget_returnsFalse() {
        Category cat = new Category();
        cat.setId(10L);
        cat.setBudgetId(1L);

        CreateTagDto dto = new CreateTagDto();
        dto.setBudgetId(1L);
        dto.setCategoryIds(List.of(10L, 99L));

        when(this.categoryService.findAll(1L, List.of(10L, 99L))).thenReturn(List.of(cat));

        assertFalse(this.validator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("categoryIds");
    }
}
