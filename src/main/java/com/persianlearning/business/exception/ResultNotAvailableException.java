package com.persianlearning.business.exception;

// no completed exercise result is ready to show
public class ResultNotAvailableException extends BusinessException {

    public ResultNotAvailableException(String field, String message) {
        super(field, message);
    }
}
