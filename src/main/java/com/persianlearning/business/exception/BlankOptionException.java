package com.persianlearning.business.exception;

public class BlankOptionException extends InvalidMCQException {

    private final String field;

    public BlankOptionException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
