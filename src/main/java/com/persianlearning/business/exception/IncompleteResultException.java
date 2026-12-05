package com.persianlearning.business.exception;

// the result is partial or does not match its questions, so it must not be shown as finished
public class IncompleteResultException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public IncompleteResultException(String field, String message) {
        super(field, message);
    }
}
