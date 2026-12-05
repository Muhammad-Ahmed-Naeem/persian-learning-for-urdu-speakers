package com.persianlearning.business.exception;

// thrown when persian typing question fails business rules
public class InvalidPersianTypingException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public InvalidPersianTypingException(String message) {
        super(message);
    }

    public InvalidPersianTypingException(String field, String message) {
        super(field, message);
    }
}
