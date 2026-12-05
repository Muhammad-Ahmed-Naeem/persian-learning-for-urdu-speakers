package com.persianlearning.business.exception;

public class QuestionNotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public QuestionNotFoundException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
