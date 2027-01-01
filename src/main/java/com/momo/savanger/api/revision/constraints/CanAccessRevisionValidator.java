package com.momo.savanger.api.revision.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.revision.Revision;
import com.momo.savanger.api.revision.RevisionService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanAccessRevisionValidator implements
        ConstraintValidator<CanAccessRevision, Long> {

    private final RevisionService revisionService;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    public boolean isValid(Long id, ConstraintValidatorContext constraintValidatorContext) {
        if (id == null) {
            return true;
        }

        final Revision revision = this.revisionService.findById(id);
        final User user = SecurityUtils.getCurrentUser();

        this.budgetPermissionService.requirePermission(
                user,
                revision.getBudgetId(),
                BudgetPermission.VIEW_BUDGET,
                true
        );
        return true;
    }
}
