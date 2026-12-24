package com.momo.savanger.api.tag.constraints;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.TagService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CanAccessTagValidator implements ConstraintValidator<CanAccessTag, Long> {

    private final TagService tagService;

    private final BudgetService budgetService;

    @Override
    public boolean isValid(Long tagId, ConstraintValidatorContext constraintValidatorContext) {
        if (tagId == null) {
            return true;
        }

        final Optional<ApiException> exception = ApiException.tryCatch(
                ApiErrorCode.ERR_0006,
                () -> this.tagService.findById(tagId)
        );

        if (exception.isPresent()) {
            return ValidationUtil.fail(
                    constraintValidatorContext,
                    "tagId",
                    exception.get().getMessage()
            );
        }

        final Tag tag = this.tagService.findById(tagId);
        final User user = SecurityUtils.getCurrentUser();

        return this.budgetService.isUserPermitted(user, tag.getBudgetId());
    }
}
