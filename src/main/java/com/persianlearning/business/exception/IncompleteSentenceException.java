package com.persianlearning.business.exception;

public class IncompleteSentenceException extends BusinessException {

    public IncompleteSentenceException(String field, String message) {
        super(field, message);
    }
}
