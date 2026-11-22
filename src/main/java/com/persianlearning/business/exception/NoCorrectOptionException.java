package com.persianlearning.business.exception;

public class NoCorrectOptionException extends RuntimeException {

    private final String field;

    public NoCorrectOptionException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
