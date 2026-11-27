package com.persianlearning.business.exception;

public class InvalidMCQException extends BusinessException {

    public InvalidMCQException(String message) {
        super(message);
    }

    public InvalidMCQException(String field, String message) {
        super(field, message);
    }
}
