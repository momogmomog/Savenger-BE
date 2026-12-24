package com.momo.savanger.api.category.constraints;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryService;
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
public class CanAccessCategoryValidator implements ConstraintValidator<CanAccessCategory, Long> {

    private final CategoryService categoryService;

    private final BudgetService budgetService;

    @Override
    public boolean isValid(Long categoryId, ConstraintValidatorContext constraintValidatorContext) {
        if (categoryId == null) {
            return true;
        }

        final Optional<ApiException> exception = ApiException.tryCatch(
                ApiErrorCode.ERR_0005,
                () -> this.categoryService.findById(categoryId)
        );

        if (exception.isPresent()) {
            return ValidationUtil.fail(
                    constraintValidatorContext,
                    "categoryId",
                    exception.get().getMessage()
            );
        }

        final Category category = this.categoryService.findById(categoryId);
        final User user = SecurityUtils.getCurrentUser();

        return this.budgetService.isUserPermitted(user, category.getBudgetId());
    }
}
