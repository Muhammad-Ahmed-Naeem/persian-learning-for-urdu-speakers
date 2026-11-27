package com.persianlearning.business.exception;

public class DuplicateAcceptedAnswerException extends BusinessException {

    public DuplicateAcceptedAnswerException(String field, String message) {
        super(field, message);
    }
}
