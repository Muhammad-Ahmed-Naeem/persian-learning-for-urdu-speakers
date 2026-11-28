package com.persianlearning.business.exception;

// thrown when persian typing question fails business rules
public class InvalidPersianTypingException extends BusinessException {

    public InvalidPersianTypingException(String message) {
        super(message);
    }

    public InvalidPersianTypingException(String field, String message) {
        super(field, message);
    }
}
