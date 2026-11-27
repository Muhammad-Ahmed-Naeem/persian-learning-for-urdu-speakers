package com.persianlearning.business.exception;

public class QuestionNotFoundException extends BusinessException {

    private final String field;

    public QuestionNotFoundException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
