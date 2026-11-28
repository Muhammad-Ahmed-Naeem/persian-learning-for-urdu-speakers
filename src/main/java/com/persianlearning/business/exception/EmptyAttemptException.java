package com.persianlearning.business.exception;

// thrown when learner attempts an exercise but chapter has no questions
public class EmptyAttemptException extends BusinessException {

    public EmptyAttemptException(String message) {
        super(message);
    }

    public EmptyAttemptException(String field, String message) {
        super(field, message);
    }
}
