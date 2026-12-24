package com.momo.savanger.api.category;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;

public interface CategoryService {

    Category findById(Long id);

    Optional<Category> findByIdAndBudgetId(Long categoryId, Long budgetId);

    Category create(CreateCategoryDto categoryDto);

    Category update(Long id, UpdateCategoryDto categoryDto);

    boolean isCategoryValid(Long categoryId, Long budgetId);

    Page<Category> searchCategories(CategoryQuery query);

    List<Category> findAll(Long budgetId, List<Long> categoryIds);
}
