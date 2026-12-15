package com.wildbite.exception;

import org.springframework.http.HttpStatus;

/**
 * Domain exception carrying an explicit HTTP status code for REST error responses.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
