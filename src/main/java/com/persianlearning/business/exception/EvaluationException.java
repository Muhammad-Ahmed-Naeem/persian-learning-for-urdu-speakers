package com.persianlearning.business.exception;

// thrown when exercise evaluation fails unexpectedly
public class EvaluationException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public EvaluationException(String message) {
        super(message);
    }

    public EvaluationException(Throwable cause) {
        super("Could not evaluate the exercise.");
        initCause(cause);
    }

    public EvaluationException(String field, String message) {
        super(field, message);
    }
}
