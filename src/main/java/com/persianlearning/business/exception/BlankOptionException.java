package com.persianlearning.business.exception;

public class BlankOptionException extends RuntimeException {

    private final String field;

    public BlankOptionException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
