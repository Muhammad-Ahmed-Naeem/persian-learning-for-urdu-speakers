package com.persianlearning.business.exception;

public class DuplicateOptionException extends InvalidMCQException {

    private final String field;

    public DuplicateOptionException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
