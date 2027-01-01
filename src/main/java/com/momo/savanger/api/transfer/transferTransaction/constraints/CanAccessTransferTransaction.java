package com.momo.savanger.api.transfer.transferTransaction.constraints;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
@Constraint(validatedBy = CanAccessTransferTransactionValidator.class)
public @interface CanAccessTransferTransaction {

    BudgetPermission permission() default BudgetPermission.VIEW_BUDGET;

    boolean requireBothBudgets() default false;

    String message() default "You do not have access to this transfer";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
