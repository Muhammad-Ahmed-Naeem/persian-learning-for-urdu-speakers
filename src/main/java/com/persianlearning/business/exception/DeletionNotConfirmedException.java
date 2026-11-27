package com.persianlearning.business.exception;

public class DeletionNotConfirmedException extends BusinessException {

    private final String field;

    public DeletionNotConfirmedException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
