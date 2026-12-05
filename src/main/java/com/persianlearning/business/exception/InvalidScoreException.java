package com.persianlearning.business.exception;

// a question score or the overall score is outside 0 to 100
public class InvalidScoreException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public InvalidScoreException(String field, String message) {
        super(field, message);
    }
}
