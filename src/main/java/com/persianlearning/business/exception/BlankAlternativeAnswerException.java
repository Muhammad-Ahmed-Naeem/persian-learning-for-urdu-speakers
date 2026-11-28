package com.persianlearning.business.exception;

public class BlankAlternativeAnswerException extends BusinessException {

    public BlankAlternativeAnswerException(String field, String message) {
        super(field, message);
    }
}
