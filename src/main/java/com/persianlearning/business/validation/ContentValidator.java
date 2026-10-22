package com.persianlearning.business.validation;

public class ContentValidator {

    public ValidationResult validateContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            return ValidationResult.error("content", "Content cannot be empty.");
        }
        return ValidationResult.ok();
    }
}