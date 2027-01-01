package com.momo.savanger.api.budget.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanAccessBudgetValidator implements ConstraintValidator<CanAccessBudget, Long> {

    private final BudgetPermissionService budgetPermissionService;

    private boolean onlyEnabled;
    private BudgetPermission permission;

    @Override
    public boolean isValid(Long budgetId, ConstraintValidatorContext constraintValidatorContext) {
        if (budgetId == null) {
            return true;
        }

        final User user = SecurityUtils.getCurrentUser();
        this.budgetPermissionService.requirePermission(
                user,
                budgetId,
                this.permission,
                this.onlyEnabled
        );
        return true;
    }

    @Override
    public void initialize(CanAccessBudget constraintAnnotation) {
        this.onlyEnabled = constraintAnnotation.onlyEnabled();
        this.permission = constraintAnnotation.permission();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }
}
