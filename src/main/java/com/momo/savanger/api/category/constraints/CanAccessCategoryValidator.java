package com.momo.savanger.api.category.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanAccessCategoryValidator implements ConstraintValidator<CanAccessCategory, Long> {

    private final CategoryService categoryService;

    private final BudgetPermissionService budgetPermissionService;

    private BudgetPermission permission;

    @Override
    public void initialize(CanAccessCategory constraintAnnotation) {
        this.permission = constraintAnnotation.permission();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long categoryId, ConstraintValidatorContext constraintValidatorContext) {
        if (categoryId == null) {
            return true;
        }

        final Category category = this.categoryService.findById(categoryId);
        final User user = SecurityUtils.getCurrentUser();

        this.budgetPermissionService.requirePermission(
                user,
                category.getBudgetId(),
                this.permission,
                true
        );
        return true;
    }
}
