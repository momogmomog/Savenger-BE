package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.tag.CreateTagDto;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagMapper;
import com.momo.savanger.api.tag.TagRepository;
import com.momo.savanger.api.tag.TagServiceImpl;
import com.momo.savanger.api.tag.UpdateTagDto;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.constants.EntityGraphs;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
public class TagServiceTest {

    @Mock
    private TagRepository tagRepository;

    @Mock
    private TagMapper tagMapper;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private TagServiceImpl tagService;

    @Test
    public void testCreate_withCategoriesAndType_assignsCategoriesAndDefaultsActive() {
        CreateTagDto dto = new CreateTagDto();
        dto.setTagName("Groceries");
        dto.setBudgetId(1L);
        dto.setTransactionType(TransactionType.EXPENSE);
        dto.setCategoryIds(List.of(10L, 11L));

        Tag mapped = new Tag();
        mapped.setId(5L);
        mapped.setTagName("Groceries");
        mapped.setBudgetId(1L);
        mapped.setActive(null);
        mapped.setTransactionType(TransactionType.EXPENSE);

        Category cat1 = new Category();
        cat1.setId(10L);
        Category cat2 = new Category();
        cat2.setId(11L);

        when(this.tagMapper.toTag(dto)).thenReturn(mapped);
        when(this.categoryService.findAll(1L, List.of(10L, 11L))).thenReturn(List.of(cat1, cat2));
        when(this.tagRepository.saveAndFlush(mapped)).thenReturn(mapped);
        when(this.tagRepository.findAll(any(Specification.class), eq(EntityGraphs.TAG_CATEGORIES)))
                .thenReturn(List.of(mapped));

        Tag result = this.tagService.create(dto);

        assertTrue(result.getActive());
        assertEquals(BigDecimal.ZERO, result.getBudgetCap());
        assertEquals(2, result.getCategories().size());
        assertEquals(TransactionType.EXPENSE, result.getTransactionType());
    }

    @Test
    public void testUpdate_clearsCategoriesAndHidesTag() {
        Category cat1 = new Category();
        cat1.setId(10L);

        Tag existing = new Tag();
        existing.setId(5L);
        existing.setTagName("Groceries");
        existing.setBudgetId(1L);
        existing.setBudgetCap(BigDecimal.valueOf(100));
        existing.setActive(true);
        existing.setTransactionType(TransactionType.EXPENSE);
        existing.setCategories(new ArrayList<>(List.of(cat1)));

        UpdateTagDto dto = new UpdateTagDto();
        dto.setTagName("HiddenTag");
        dto.setBudgetId(1L);
        dto.setBudgetCap(BigDecimal.valueOf(50));
        dto.setActive(false);
        dto.setTransactionType(null);
        dto.setCategoryIds(List.of());

        when(this.tagRepository.findAll(any(Specification.class), eq(EntityGraphs.TAG_CATEGORIES)))
                .thenReturn(List.of(existing));
        doAnswer(inv -> {
            UpdateTagDto source = inv.getArgument(0);
            Tag target = inv.getArgument(1);
            target.setTagName(source.getTagName());
            target.setBudgetCap(source.getBudgetCap());
            target.setActive(source.getActive());
            target.setTransactionType(source.getTransactionType());
            return null;
        }).when(this.tagMapper).mergeIntoTag(dto, existing);
        when(this.tagRepository.saveAndFlush(existing)).thenReturn(existing);

        Tag result = this.tagService.update(5L, dto);

        assertEquals("HiddenTag", result.getTagName());
        assertFalse(result.getActive());
        assertTrue(result.getCategories().isEmpty());
        verify(this.categoryService, never()).findAll(any(), any());
    }

    @Test
    public void testUpdate_differentBudgetId_throwsErr0024() {
        Tag existing = new Tag();
        existing.setId(5L);
        existing.setBudgetId(1L);

        UpdateTagDto dto = new UpdateTagDto();
        dto.setTagName("Test");
        dto.setBudgetId(2L);
        dto.setActive(true);

        when(this.tagRepository.findAll(any(Specification.class), eq(EntityGraphs.TAG_CATEGORIES)))
                .thenReturn(List.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> this.tagService.update(5L, dto));
        assertEquals(ApiErrorCode.ERR_0024, ex.getErrorCode());
    }

    @Test
    public void testFindByBudgetAndIdContaining_emptyIds_returnsEmptyWithoutQuery() {
        assertTrue(this.tagService.findByBudgetAndIdContaining(List.of(), 1L).isEmpty());
        assertTrue(this.tagService.findByBudgetAndIdContainingFetchCategories(null, 1L).isEmpty());
        verify(this.tagRepository, never()).findAll(any(Specification.class), any());
    }
}
