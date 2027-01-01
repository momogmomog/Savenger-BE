package com.momo.savanger.api.budget.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Constraint(validatedBy = CanAccessBudgetValidator.class)
public @interface CanAccessBudget {

    boolean onlyEnabled() default true;

    BudgetPermission permission() default BudgetPermission.VIEW_BUDGET;

    String message() default "Invalid budget ID!";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
