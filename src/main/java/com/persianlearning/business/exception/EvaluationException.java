package com.persianlearning.business.exception;

// thrown when exercise evaluation fails unexpectedly
public class EvaluationException extends BusinessException {

    public EvaluationException(String message) {
        super(message);
    }

    public EvaluationException(String field, String message) {
        super(field, message);
    }
}
