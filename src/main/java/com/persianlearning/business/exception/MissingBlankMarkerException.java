package com.persianlearning.business.exception;

public class MissingBlankMarkerException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public MissingBlankMarkerException(String field, String message) {
        super(field, message);
    }
}
