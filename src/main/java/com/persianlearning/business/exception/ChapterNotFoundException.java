package com.persianlearning.business.exception;

public class ChapterNotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public ChapterNotFoundException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
