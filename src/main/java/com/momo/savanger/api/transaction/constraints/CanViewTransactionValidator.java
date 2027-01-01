package com.momo.savanger.api.transaction.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanViewTransactionValidator implements
        ConstraintValidator<CanViewTransaction, Long> {

    private final TransactionService transactionService;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    public boolean isValid(Long id,
            ConstraintValidatorContext constraintValidatorContext) {
        if (id == null) {
            return true;
        }

        final Transaction transaction = this.transactionService.findById(id);
        this.budgetPermissionService.requirePermission(
                SecurityUtils.getCurrentUser(),
                transaction.getBudgetId(),
                BudgetPermission.VIEW_BUDGET,
                false
        );
        return true;
    }

    @Override
    public void initialize(CanViewTransaction constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }
}
