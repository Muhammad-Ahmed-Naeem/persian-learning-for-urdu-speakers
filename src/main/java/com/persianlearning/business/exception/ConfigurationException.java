package com.persianlearning.business.exception;

// Raised when client or server startup configuration is missing or invalid.
public class ConfigurationException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ConfigurationException(String field, String message) {
        super(field, message);
    }
}
