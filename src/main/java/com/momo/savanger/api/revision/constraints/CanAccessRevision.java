package com.momo.savanger.api.revision.constraints;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CanAccessRevisionValidator.class)
public @interface CanAccessRevision {

    String message() default "Invalid revision ID!";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
