package ru.practicum.ewm.user.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmailValidator.class)
public @interface Email {

	String message() default "имя в почте не длиннее 64 символов, домен не длиннее 63";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
