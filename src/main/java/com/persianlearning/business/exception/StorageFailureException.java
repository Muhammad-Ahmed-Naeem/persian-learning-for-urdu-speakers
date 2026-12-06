package com.persianlearning.business.exception;

/** Signals that a storage operation failed through the local facade. */
public class StorageFailureException extends RuntimeException {
    public StorageFailureException(String message, Throwable cause) {
        super(message, cause);
    }
}
