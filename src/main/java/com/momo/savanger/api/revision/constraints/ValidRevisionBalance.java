package com.momo.savanger.api.revision.constraints;

import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Constraint(validatedBy = ValidRevisionBalanceValidator.class)
public @interface ValidRevisionBalance {

    String message() default ValidationMessages.REVISION_REAL_BALANCE_CANNOT_BE_NEGATIVE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
