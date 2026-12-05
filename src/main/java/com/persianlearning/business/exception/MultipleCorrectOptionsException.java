package com.persianlearning.business.exception;

public class MultipleCorrectOptionsException extends InvalidMCQException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public MultipleCorrectOptionsException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
