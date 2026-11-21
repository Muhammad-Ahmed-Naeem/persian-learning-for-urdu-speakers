package com.persianlearning.business.validation;

import com.persianlearning.model.McqOption;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Validator for UC-05: Multiple Choice Questions
// Implemented by Ahmed Naeem
public class McqValidator {

    // validates prompt text and options list according to SRS rules BR-03 and BR-05
    public static ValidationResult validate(String prompt, List<McqOption> options) {
        // rule 1: prompt must not be blank
        if (isBlank(prompt)) {
            return ValidationResult.error("prompt",
                    "Question prompt cannot be empty. Please enter a question prompt.");
        }

        // rule 2: options list must exist and have at least 2 items
        if (options == null || options.isEmpty()) {
            return ValidationResult.error("options",
                    "A multiple-choice question requires at least two answer options.");
        }

        if (options.size() < 2) {
            return ValidationResult.error("options",
                    "Please provide at least two answer options for this question.");
        }

        int correctCount = 0;
        Set<String> seenTexts = new HashSet<>();

        // check each option one by one
        for (int i = 0; i < options.size(); i++) {
            McqOption opt = options.get(i);

            if (opt == null || isBlank(opt.getOptionText())) {
                return ValidationResult.error("options",
                        "Option " + (i + 1) + " cannot be blank. Please enter text for every option.");
            }

            // check for duplicate options (ignoring case and surrounding spaces)
            String normalized = opt.getOptionText().trim().toLowerCase();
            if (seenTexts.contains(normalized)) {
                return ValidationResult.error("options",
                        "Duplicate option found: \"" + opt.getOptionText().trim() + "\". All options must be distinct.");
            }
            seenTexts.add(normalized);

            // count how many options are selected as the right answer
            if (opt.isCorrect()) {
                correctCount++;
            }
        }

        // rule 3: exactly one option must be marked correct
        if (correctCount == 0) {
            return ValidationResult.error("correctOption",
                    "No correct answer selected. Please mark exactly one option as correct.");
        }

        if (correctCount > 1) {
            return ValidationResult.error("correctOption",
                    "Multiple options are marked as correct. Please select only one correct option.");
        }

        return ValidationResult.ok();
    }

    // helper method to check for null or whitespace-only text
    private static boolean isBlank(String text) {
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
