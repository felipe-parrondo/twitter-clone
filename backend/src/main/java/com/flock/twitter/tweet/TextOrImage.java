package com.flock.twitter.tweet;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A tweet may leave out its text or its image, but not both. Reported as a problem with the text. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TextOrImage.Validator.class)
@interface TextOrImage {

    String message() default "Write something first";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<TextOrImage, CreateTweetRequest> {

        @Override
        public boolean isValid(CreateTweetRequest tweet, ConstraintValidatorContext context) {
            if (!tweet.content().isEmpty() || tweet.image() != null) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("content").addConstraintViolation();
            return false;
        }
    }
}
