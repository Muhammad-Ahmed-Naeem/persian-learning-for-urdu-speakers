package com.persianlearning.business.exception;

public class MissingBlankMarkerException extends BusinessException {

    public MissingBlankMarkerException(String field, String message) {
        super(field, message);
    }
}
