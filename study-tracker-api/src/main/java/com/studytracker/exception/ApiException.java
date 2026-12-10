package com.studytracker.exception;

import org.springframework.http.HttpStatus;

/** Erro de API com status HTTP explicito (401, 403, 409, 429...). */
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
