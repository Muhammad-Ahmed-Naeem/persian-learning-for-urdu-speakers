package com.persianlearning.business.exception;

public class BlankModelAnswerException extends BusinessException {

    public BlankModelAnswerException(String field, String message) {
        super(field, message);
    }
}
