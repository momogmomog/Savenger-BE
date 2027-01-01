package com.momo.savanger.api.tag.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanAccessTagValidator implements ConstraintValidator<CanAccessTag, Long> {

    private final TagService tagService;

    private final BudgetPermissionService budgetPermissionService;

    private BudgetPermission permission;

    @Override
    public void initialize(CanAccessTag constraintAnnotation) {
        this.permission = constraintAnnotation.permission();
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(Long tagId, ConstraintValidatorContext constraintValidatorContext) {
        if (tagId == null) {
            return true;
        }

        final Tag tag = this.tagService.findById(tagId);
        final User user = SecurityUtils.getCurrentUser();

        this.budgetPermissionService.requirePermission(
                user,
                tag.getBudgetId(),
                this.permission,
                true
        );
        return true;
    }
}
