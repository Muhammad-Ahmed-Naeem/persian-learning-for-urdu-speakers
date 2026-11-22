package com.persianlearning.business.exception;

public class ConflictingPairException extends RuntimeException {

    private final String field;

    public ConflictingPairException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
