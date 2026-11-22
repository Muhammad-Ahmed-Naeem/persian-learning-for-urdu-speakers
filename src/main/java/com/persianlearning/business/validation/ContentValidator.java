package com.persianlearning.business.validation;

public class ContentValidator {

    public static final int MAX_CONTENT_LENGTH = 5000;

    public ValidationResult validateContent(String content) {
        if (isBlank(content)) {
            return ValidationResult.error("content", "Content cannot be empty.");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            return ValidationResult.error("content", "Content is too long. Maximum " + MAX_CONTENT_LENGTH + " characters allowed.");
        }
        return ValidationResult.ok();
    }

    private boolean isBlank(String text) {
        if (text == null) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!(Character.isWhitespace(c)
                    || Character.isSpaceChar(c)
                    || Character.getType(c) == Character.FORMAT)) {
                return false;
            }
        }
        return true;
    }
}
