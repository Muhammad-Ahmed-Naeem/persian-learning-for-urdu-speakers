package com.persianlearning.contract;

public class RemoteAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final boolean outcomeUnknown;

    public RemoteAccessException(String message) {
        this(message, null, false);
    }

    public RemoteAccessException(String message, Throwable cause) {
        this(message, cause, false);
    }

    public RemoteAccessException(String message, Throwable cause, boolean outcomeUnknown) {
        super(message, cause);
        this.outcomeUnknown = outcomeUnknown;
    }

    public boolean isOutcomeUnknown() {
        return outcomeUnknown;
    }
}
