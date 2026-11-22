package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BlankOptionException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.DuplicateOptionException;
import com.persianlearning.business.exception.InsufficientOptionsException;
import com.persianlearning.business.exception.MultipleCorrectOptionsException;
import com.persianlearning.business.exception.NoCorrectOptionException;
import com.persianlearning.model.McqOption;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Validator for Uc5- Mcqs

public class McqValidator {

    // validates prompt text and options list according to SRS rules BR-03 and BR-05
    public static ValidationResult validate(String prompt, List<McqOption> options) {
        try {
            validateOrThrow(prompt, options);
            return ValidationResult.ok();
        } catch (BlankPromptException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InsufficientOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (DuplicateOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (NoCorrectOptionException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (MultipleCorrectOptionsException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        }
    }

    public static void validateOrThrow(String prompt, List<McqOption> options) {
        
    	// R1: prompt must not be blank
        if (isBlank(prompt)) {
            throw new BlankPromptException("prompt",
                    "Question prompt cannot be empty. Please enter a question prompt.");
        }

        // R2: options list must exist and have atleast 2 items
        if (options == null || options.isEmpty()) {
            throw new InsufficientOptionsException("options",
                    "A multiple-choice question requires at least two answer options.");
        }

        if (options.size() < 2) {
            throw new InsufficientOptionsException("options",
                    "Please provide at least two answer options for this question.");
        }

        int correctCount = 0;
        Set<String> seenTexts = new HashSet<>();

        // check each option one by one
        for (int i = 0; i < options.size(); i++) {
            McqOption opt = options.get(i);

            if (opt == null || isBlank(opt.getOptionText())) {
                throw new BlankOptionException("options",
                        "Option " + (i + 1) + " cannot be blank. Please enter text for every option.");
            }

            // check for duplicate options (ignoring case and surrounding spaces)
            String normalized = opt.getOptionText().trim().toLowerCase();
            if (seenTexts.contains(normalized)) {
                throw new DuplicateOptionException("options",
                        "Duplicate option found: \"" + opt.getOptionText().trim() + "\". All options must be distinct.");
            }
            seenTexts.add(normalized);

            // count how many options are selected as the right answer
            if (opt.isCorrect()) {
                correctCount++;
            }
        }

        
        // R3: exactly one option must be marked correct
        if (correctCount == 0) {
            throw new NoCorrectOptionException("correctOption",
                    "No correct answer selected. Please mark exactly one option as correct.");
        }

        if (correctCount > 1) {
            throw new MultipleCorrectOptionsException("correctOption",
                    "Multiple options are marked as correct. Please select only one correct option.");
        }
    }

    // helper func to check for null or whitespace only text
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
