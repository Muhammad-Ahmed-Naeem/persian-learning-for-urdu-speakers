package com.persianlearning.business.exception;

public class IncompleteSentenceException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public IncompleteSentenceException(String field, String message) {
        super(field, message);
    }
}
