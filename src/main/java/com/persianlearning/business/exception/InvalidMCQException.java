package com.persianlearning.business.exception;

public class InvalidMCQException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public InvalidMCQException(String message) {
        super(message);
    }

    public InvalidMCQException(String field, String message) {
        super(field, message);
    }
}
