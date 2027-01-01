package com.momo.savanger.api.revision.constraints;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.revision.CreateRevisionDto;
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
public class ValidRevisionBalanceValidator implements
        ConstraintValidator<ValidRevisionBalance, CreateRevisionDto> {

    private final BudgetService budgetService;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    public boolean isValid(CreateRevisionDto dto,
            ConstraintValidatorContext constraintValidatorContext) {
        if (dto == null || dto.getBudgetId() == null) {
            return true;
        }

        final User user = SecurityUtils.getCurrentUser();
        if (user == null || !this.budgetPermissionService.hasPermission(
                user,
                dto.getBudgetId(),
                BudgetPermission.PERFORM_REVISION,
                true
        )) {
            return true;
        }

        if (!this.budgetService.isBudgetValid(dto.getBudgetId())) {
            return true;
        }

        final BudgetStatistics statistics = this.budgetService.getStatistics(dto.getBudgetId());

        if (!statistics.isRealBalanceNonNegative(dto.getBalance())) {
            return ValidationUtil.fail(
                    constraintValidatorContext,
                    "balance",
                    ValidationMessages.REVISION_REAL_BALANCE_CANNOT_BE_NEGATIVE
            );
        }

        return true;
    }
}
