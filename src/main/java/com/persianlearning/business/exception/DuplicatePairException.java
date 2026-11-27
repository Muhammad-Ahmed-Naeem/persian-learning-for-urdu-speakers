package com.persianlearning.business.exception;

public class DuplicatePairException extends BusinessException {

    private final String field;

    public DuplicatePairException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
