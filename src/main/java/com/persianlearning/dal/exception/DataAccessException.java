package com.persianlearning.dal.exception;

// for persistence failure..
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
