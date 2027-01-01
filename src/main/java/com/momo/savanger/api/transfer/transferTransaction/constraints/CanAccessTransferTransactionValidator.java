package com.momo.savanger.api.transfer.transferTransaction.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transfer.Transfer;
import com.momo.savanger.api.transfer.TransferService;
import com.momo.savanger.api.transfer.transferTransaction.TransferTransaction;
import com.momo.savanger.api.transfer.transferTransaction.TransferTransactionService;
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
public class CanAccessTransferTransactionValidator implements
        ConstraintValidator<CanAccessTransferTransaction, Long> {

    private final TransferService transferService;

    private final BudgetPermissionService budgetPermissionService;

    private final TransferTransactionService transferTransactionService;

    private BudgetPermission permission;
    private boolean requireBothBudgets;

    @Override
    public void initialize(CanAccessTransferTransaction constraintAnnotation) {
        this.permission = constraintAnnotation.permission();
        this.requireBothBudgets = constraintAnnotation.requireBothBudgets();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long transferTransactionId,
            ConstraintValidatorContext constraintValidatorContext) {
        if (transferTransactionId == null) {
            return false;
        }

        final TransferTransaction transferTransaction = this.transferTransactionService
                .getTransferTransaction(transferTransactionId);

        final Transfer transfer = this.transferService.getById(transferTransaction.getTransferId());
        final User user = SecurityUtils.getCurrentUser();

        if (this.requireBothBudgets) {
            this.budgetPermissionService.requirePermission(
                    user,
                    transfer.getSourceBudgetId(),
                    this.permission,
                    true
            );
            this.budgetPermissionService.requirePermission(
                    user,
                    transfer.getReceiverBudgetId(),
                    this.permission,
                    true
            );
            return true;
        }

        final boolean canAccessSource = this.budgetPermissionService.hasPermission(
                user,
                transfer.getSourceBudgetId(),
                this.permission,
                true
        );
        final boolean canAccessReceiver = this.budgetPermissionService.hasPermission(
                user,
                transfer.getReceiverBudgetId(),
                this.permission,
                true
        );

        if (!canAccessSource && !canAccessReceiver) {
            throw ApiException.with(ApiErrorCode.ERR_0025);
        }

        return true;
    }
}
