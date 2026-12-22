package com.flock.twitter.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.Map;

/** For values that only turn out to be invalid when they are used. Becomes a 400, like failed validation. */
public class InvalidFieldException extends ErrorResponseException {

    public InvalidFieldException(String field, String message) {
        super(HttpStatus.BAD_REQUEST, ApiExceptionHandler.invalidFields(HttpStatus.BAD_REQUEST, Map.of(field, message)),
                null);
    }
}
