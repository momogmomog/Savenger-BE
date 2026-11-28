package com.momo.savanger.api.transaction.constraints;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidAnalyticsQueryValidator.class)
public @interface ValidAnalyticsQuery {

    String message() default "Field 'dateCreated' is required when querying revised transactions without a revisionId.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
