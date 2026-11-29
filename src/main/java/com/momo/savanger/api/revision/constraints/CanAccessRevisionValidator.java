package com.momo.savanger.api.revision.constraints;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.revision.Revision;
import com.momo.savanger.api.revision.RevisionService;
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
public class CanAccessRevisionValidator implements
        ConstraintValidator<CanAccessRevision, Long> {

    private final RevisionService revisionService;

    private final BudgetService budgetService;

    @Override
    public boolean isValid(Long id, ConstraintValidatorContext constraintValidatorContext) {
        if (id == null) {
            return ValidationUtil.fail(constraintValidatorContext, null,
                    ValidationMessages.REVISION_DOES_NOT_EXIST);
        }

        final Revision revision = this.revisionService.findByIdIfExists(id)
                .orElse(null);

        if (revision == null) {
            return ValidationUtil.fail(constraintValidatorContext, null,
                    ValidationMessages.REVISION_DOES_NOT_EXIST);
        }

        final User user = SecurityUtils.getCurrentUser();

        if (!this.budgetService.isUserPermitted(user, revision.getBudgetId())) {
            return ValidationUtil.fail(constraintValidatorContext, null,
                    ValidationMessages.ACCESS_DENIED);
        }

        return true;
    }
}
