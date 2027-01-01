package com.momo.savanger.api.transaction.recurring.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ValidRecurringTransactionValidator implements
        ConstraintValidator<ValidRecurringTransaction, Long> {

    private final RecurringTransactionService recurringTransactionService;

    private final BudgetPermissionService budgetPermissionService;

    private BudgetPermission permission;

    @Override
    public void initialize(ValidRecurringTransaction constraintAnnotation) {
        this.permission = constraintAnnotation.permission();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long id, ConstraintValidatorContext constraintValidatorContext) {
        final RecurringTransaction rTransaction = this.recurringTransactionService.findByIdIfExists(
                        id)
                .orElse(null);

        if (rTransaction == null) {
            return ValidationUtil.fail(constraintValidatorContext, null,
                    ValidationMessages.R_TRANSACTION_ID_NOT_EXIST);
        }

        final User user = SecurityUtils.getCurrentUser();
        this.budgetPermissionService.requirePermission(
                user,
                rTransaction.getBudgetId(),
                this.permission,
                true
        );

        return true;
    }
}
