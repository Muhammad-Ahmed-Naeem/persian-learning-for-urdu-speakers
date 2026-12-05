package com.persianlearning.contract;

public class RemoteServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String errorCode;
    private final String field;

    public RemoteServiceException(String message) {
        this("SERVICE_ERROR", null, message);
    }

    public RemoteServiceException(String errorCode, String field, String message) {
        super(message);
        this.errorCode = errorCode;
        this.field = field;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getField() {
        return field;
    }

    // don't capture server stack frames across RMI
    @Override
    public synchronized Throwable fillInStackTrace() {
        return this;
    }
}
