package com.momo.savanger.api.tag.constraints;

import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Constraint(validatedBy = CanAccessTagValidator.class)
public @interface CanAccessTag {

    String message() default ValidationMessages.CAN_ACCESS_TAG;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
