package com.studytracker.exception;

/** Violacao de regra de negocio (resulta em HTTP 400). */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
