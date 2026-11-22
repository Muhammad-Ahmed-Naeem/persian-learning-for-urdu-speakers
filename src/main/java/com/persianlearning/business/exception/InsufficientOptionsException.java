package com.persianlearning.business.exception;

public class InsufficientOptionsException extends RuntimeException {

    private final String field;

    public InsufficientOptionsException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
