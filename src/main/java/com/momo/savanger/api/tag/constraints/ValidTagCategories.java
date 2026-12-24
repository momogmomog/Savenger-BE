package com.momo.savanger.api.tag.constraints;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Constraint(validatedBy = ValidTagCategoriesValidator.class)
public @interface ValidTagCategories {

    String message() default "Tag categories are not valid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
