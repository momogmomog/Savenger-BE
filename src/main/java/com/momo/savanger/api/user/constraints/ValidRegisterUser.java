package com.momo.savanger.api.user.constraints;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Constraint(validatedBy = ValidRegisterUserValidator.class)
public @interface ValidRegisterUser {

    String message() default "Registration data is not valid.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
