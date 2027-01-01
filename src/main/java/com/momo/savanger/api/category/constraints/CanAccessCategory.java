package com.momo.savanger.api.category.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Constraint(validatedBy = CanAccessCategoryValidator.class)
public @interface CanAccessCategory {

    BudgetPermission permission() default BudgetPermission.VIEW_BUDGET;

    String message() default ValidationMessages.CAN_ACCESS_CATEGORY;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
