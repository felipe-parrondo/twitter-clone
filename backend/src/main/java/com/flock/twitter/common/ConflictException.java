package com.flock.twitter.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.Map;

/** The request is valid but clashes with existing data. Becomes a 409 with messages per field. */
public class ConflictException extends ErrorResponseException {

    public ConflictException(String detail, Map<String, String> errors) {
        super(HttpStatus.CONFLICT, problem(detail, errors), null);
    }

    private static ProblemDetail problem(String detail, Map<String, String> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail);
        problem.setProperty(ApiExceptionHandler.ERRORS, errors);
        return problem;
    }
}
