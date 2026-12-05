package com.persianlearning.business.exception;

public class BlankModelAnswerException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public BlankModelAnswerException(String field, String message) {
        super(field, message);
    }
}
