package com.persianlearning.business.exception;

public class BlankAlternativeAnswerException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public BlankAlternativeAnswerException(String field, String message) {
        super(field, message);
    }
}
