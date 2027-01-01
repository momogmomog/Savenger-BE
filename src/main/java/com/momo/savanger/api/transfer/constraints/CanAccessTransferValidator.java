package com.momo.savanger.api.transfer.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transfer.Transfer;
import com.momo.savanger.api.transfer.TransferService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class CanAccessTransferValidator implements ConstraintValidator<CanAccessTransfer, Long> {

    private final TransferService transferService;

    private final BudgetPermissionService budgetPermissionService;

    private BudgetPermission permission;

    @Override
    public void initialize(CanAccessTransfer constraintAnnotation) {
        this.permission = constraintAnnotation.permission();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long transferId, ConstraintValidatorContext constraintValidatorContext) {
        if (transferId == null) {
            return true;
        }

        final Transfer transfer = this.transferService.getById(transferId);
        final User user = SecurityUtils.getCurrentUser();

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
}
