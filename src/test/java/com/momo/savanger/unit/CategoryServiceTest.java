package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryMapper;
import com.momo.savanger.api.category.CategoryRepository;
import com.momo.savanger.api.category.CategoryServiceImpl;
import com.momo.savanger.api.category.CreateCategoryDto;
import com.momo.savanger.api.category.UpdateCategoryDto;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    public void testCreate_defaultsActiveTrueAndZeroCap() {
        CreateCategoryDto dto = new CreateCategoryDto();
        dto.setCategoryName("Food");
        dto.setBudgetId(1L);
        dto.setTransactionType(TransactionType.EXPENSE);

        Category mapped = new Category();
        mapped.setId(10L);
        mapped.setCategoryName("Food");
        mapped.setBudgetId(1L);
        mapped.setActive(null);
        mapped.setTransactionType(TransactionType.EXPENSE);

        when(this.categoryMapper.toCategory(dto)).thenReturn(mapped);
        when(this.categoryRepository.saveAndFlush(mapped)).thenReturn(mapped);
        when(this.categoryRepository.findById(10L)).thenReturn(Optional.of(mapped));

        Category result = this.categoryService.create(dto);

        assertEquals(BigDecimal.ZERO, result.getBudgetCap());
        assertTrue(result.getActive());
        assertEquals(TransactionType.EXPENSE, result.getTransactionType());
        verify(this.categoryRepository).saveAndFlush(mapped);
    }

    @Test
    public void testUpdate_validPayload_updatesFieldsAndHidesCategory() {
        Category existing = new Category();
        existing.setId(10L);
        existing.setCategoryName("Old");
        existing.setBudgetId(1L);
        existing.setBudgetCap(BigDecimal.valueOf(200));
        existing.setActive(true);
        existing.setTransactionType(null);

        UpdateCategoryDto dto = new UpdateCategoryDto();
        dto.setCategoryName("Updated");
        dto.setBudgetCap(null);
        dto.setActive(false);
        dto.setTransactionType(TransactionType.INCOME);

        when(this.categoryRepository.findById(10L)).thenReturn(Optional.of(existing));
        doAnswer(inv -> {
            UpdateCategoryDto source = inv.getArgument(0);
            Category target = inv.getArgument(1);
            target.setCategoryName(source.getCategoryName());
            target.setBudgetCap(source.getBudgetCap());
            target.setActive(source.getActive());
            target.setTransactionType(source.getTransactionType());
            return null;
        }).when(this.categoryMapper).mergeIntoCategory(dto, existing);
        when(this.categoryRepository.saveAndFlush(existing)).thenReturn(existing);

        Category result = this.categoryService.update(10L, dto);

        assertEquals("Updated", result.getCategoryName());
        assertEquals(BigDecimal.ZERO, result.getBudgetCap());
        assertFalse(result.getActive());
        assertEquals(TransactionType.INCOME, result.getTransactionType());
        verify(this.categoryRepository).saveAndFlush(existing);
    }

    @Test
    public void testUpdate_nonExistentId_throwsApiException() {
        UpdateCategoryDto dto = new UpdateCategoryDto();
        dto.setCategoryName("Updated");
        dto.setActive(true);

        when(this.categoryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> this.categoryService.update(999L, dto));
    }

    @Test
    public void testFindByIdAndBudgetId_nullInputs_returnsEmpty() {
        assertTrue(this.categoryService.findByIdAndBudgetId(null, 1L).isEmpty());
        assertTrue(this.categoryService.findByIdAndBudgetId(1L, null).isEmpty());
    }

    @Test
    public void testUpdate_clearTransactionType_setsBoth() {
        Category existing = new Category();
        existing.setId(10L);
        existing.setCategoryName("Salary");
        existing.setBudgetId(1L);
        existing.setActive(true);
        existing.setTransactionType(TransactionType.INCOME);

        UpdateCategoryDto dto = new UpdateCategoryDto();
        dto.setCategoryName("Salary");
        dto.setBudgetCap(BigDecimal.valueOf(500));
        dto.setActive(true);
        dto.setTransactionType(null);

        when(this.categoryRepository.findById(10L)).thenReturn(Optional.of(existing));
        doAnswer(inv -> {
            UpdateCategoryDto source = inv.getArgument(0);
            Category target = inv.getArgument(1);
            target.setCategoryName(source.getCategoryName());
            target.setBudgetCap(source.getBudgetCap());
            target.setActive(source.getActive());
            target.setTransactionType(source.getTransactionType());
            return null;
        }).when(this.categoryMapper).mergeIntoCategory(dto, existing);
        when(this.categoryRepository.saveAndFlush(any(Category.class))).thenReturn(existing);

        Category result = this.categoryService.update(10L, dto);

        assertNull(result.getTransactionType());
        assertEquals(BigDecimal.valueOf(500), result.getBudgetCap());
    }
}
