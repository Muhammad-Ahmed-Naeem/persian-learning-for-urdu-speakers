package com.persianlearning.business.exception;

public class DuplicateAcceptedAnswerException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public DuplicateAcceptedAnswerException(String field, String message) {
        super(field, message);
    }
}
