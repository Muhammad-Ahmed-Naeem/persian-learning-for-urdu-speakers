package com.persianlearning.business.validation;

public class ContentValidator {

    public ValidationResult validateContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            return ValidationResult.error("content", "Content cannot be empty.");
        }
        if (content.length() > 5000) {
            return ValidationResult.error("content", "Content is too long. Maximum 5000 characters allowed.");
        }
        return ValidationResult.ok();
    }
}