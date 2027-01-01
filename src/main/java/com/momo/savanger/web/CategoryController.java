package com.momo.savanger.web;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.category.CategoryDto;
import com.momo.savanger.api.category.CategoryMapper;
import com.momo.savanger.api.category.CategoryQuery;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.category.CreateCategoryDto;
import com.momo.savanger.api.category.UpdateCategoryDto;
import com.momo.savanger.api.category.constraints.CanAccessCategory;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class CategoryController {

    private final CategoryService categoryService;

    private final CategoryMapper categoryMapper;

    @PostMapping(Endpoints.CATEGORIES)
    public CategoryDto create(@Valid @RequestBody CreateCategoryDto categoryDto) {

        return this.categoryMapper.toCategoryDto(this.categoryService.create(categoryDto));
    }

    @GetMapping(Endpoints.CATEGORY)
    public CategoryDto get(@PathVariable("id") @CanAccessCategory Long id) {
        return this.categoryMapper.toCategoryDto(this.categoryService.findById(id));
    }

    @PutMapping(Endpoints.CATEGORY)
    public CategoryDto update(
            @PathVariable("id") @CanAccessCategory(
                    permission = BudgetPermission.MANAGE_CATEGORIES
            ) Long id,
            @Valid @RequestBody UpdateCategoryDto categoryDto) {
        return this.categoryMapper.toCategoryDto(this.categoryService.update(id, categoryDto));
    }

    @PostMapping(Endpoints.CATEGORIES_SEARCH)
    public PagedModel<CategoryDto> search(@Valid @RequestBody CategoryQuery query) {
        return new PagedModel<>(
                this.categoryService.searchCategories(query).map(this.categoryMapper::toCategoryDto)
        );
    }
}
