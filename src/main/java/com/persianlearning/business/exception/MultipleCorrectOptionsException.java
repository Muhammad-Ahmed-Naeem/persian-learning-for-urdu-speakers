package com.persianlearning.business.exception;

public class MultipleCorrectOptionsException extends RuntimeException {

    private final String field;

    public MultipleCorrectOptionsException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
