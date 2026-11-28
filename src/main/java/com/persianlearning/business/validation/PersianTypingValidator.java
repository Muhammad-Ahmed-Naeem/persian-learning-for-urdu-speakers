package com.persianlearning.business.validation;

import java.util.List;

import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.dto.AlternativePersianTyping;

// UC-09: Validator for Persian Typing Questions
// Responsible for validating prompt model answer and duplicate alternatives
public class PersianTypingValidator {

    // UC-09: validate and return ValidationResult with field error details
    public static ValidationResult validate(String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        try {
            validateOrThrow(prompt, modelAnswer, alternatives);
            return ValidationResult.ok();
        } catch (BlankPromptException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankModelAnswerException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (DuplicateAcceptedAnswerException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        }
    }

    // UC-09: check business rules and throw domain exceptions
    public static void validateOrThrow(String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        // TODO: UC-09 implement validation according to SRS section 8
        // BR-02: prompt must not be blank (throw BlankPromptException)
        // BR-02: model Persian answer must not be blank (throw BlankModelAnswerException)
        // BR-03: alternative answers must not be blank or duplicate after TextNormalizer call
    }
}
