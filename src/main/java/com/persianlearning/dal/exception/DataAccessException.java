package com.persianlearning.dal.exception;

import com.persianlearning.business.exception.StorageFailureException;
public class DataAccessException extends StorageFailureException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
