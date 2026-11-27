package com.persianlearning.business.exception;

public class MultipleCorrectOptionsException extends InvalidMCQException {

    private final String field;

    public MultipleCorrectOptionsException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
