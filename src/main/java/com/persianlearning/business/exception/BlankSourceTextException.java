package com.persianlearning.business.exception;

public class BlankSourceTextException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public BlankSourceTextException(String field, String message) {
        super(field, message);
    }
}
