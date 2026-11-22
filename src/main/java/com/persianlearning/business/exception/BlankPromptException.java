package com.persianlearning.business.exception;

public class BlankPromptException extends RuntimeException {

    private final String field;

    public BlankPromptException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
