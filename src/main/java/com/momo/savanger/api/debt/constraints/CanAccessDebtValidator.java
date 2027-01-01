package com.momo.savanger.api.debt.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.debt.Debt;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class CanAccessDebtValidator implements ConstraintValidator<CanAccessDebt, Long> {

    private final DebtService debtService;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    public void initialize(CanAccessDebt constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long debtId, ConstraintValidatorContext constraintValidatorContext) {
        if (debtId == null) {
            return true;
        }

        final Debt debt = this.debtService.findById(debtId);
        final User user = SecurityUtils.getCurrentUser();

        final boolean canAccessReceiver = this.budgetPermissionService.hasPermission(
                user,
                debt.getReceiverBudgetId(),
                BudgetPermission.VIEW_BUDGET,
                true
        );
        final boolean canAccessLender = this.budgetPermissionService.hasPermission(
                user,
                debt.getLenderBudgetId(),
                BudgetPermission.VIEW_BUDGET,
                true
        );

        if (!canAccessReceiver && !canAccessLender) {
            throw ApiException.with(ApiErrorCode.ERR_0025);
        }

        return true;
    }
}
