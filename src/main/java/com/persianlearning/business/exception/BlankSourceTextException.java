package com.persianlearning.business.exception;

public class BlankSourceTextException extends BusinessException {

    public BlankSourceTextException(String field, String message) {
        super(field, message);
    }
}
