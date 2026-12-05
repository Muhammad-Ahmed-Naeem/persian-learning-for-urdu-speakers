package com.persianlearning.business.exception;

public class DeletionNotConfirmedException extends BusinessException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public DeletionNotConfirmedException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
