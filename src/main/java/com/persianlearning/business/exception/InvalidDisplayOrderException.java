package com.persianlearning.business.exception;

public class InvalidDisplayOrderException extends RuntimeException {

    private final String field;

    public InvalidDisplayOrderException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
