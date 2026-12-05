package com.persianlearning.business.exception;

// no completed exercise result is ready to show
public class ResultNotAvailableException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ResultNotAvailableException(String field, String message) {
        super(field, message);
    }
}
