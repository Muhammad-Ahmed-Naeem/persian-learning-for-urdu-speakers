package com.persianlearning.business.validation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.persianlearning.business.exception.BlankAlternativeAnswerException;
import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.business.exception.InvalidPersianTypingException;
import com.persianlearning.dto.AlternativePersianTyping;

// UC-09: Validator for Persian Typing Questions
// Responsible for validating prompt model answer and alternative accepted answers
public class PersianTypingValidator {

    // validate and return ValidationResult with field error details
    public static ValidationResult validate(String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        try {
            validateOrThrow(prompt, modelAnswer, alternatives);
            return ValidationResult.ok();
        } catch (BlankPromptException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankModelAnswerException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (BlankAlternativeAnswerException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (DuplicateAcceptedAnswerException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        } catch (InvalidPersianTypingException e) {
            return ValidationResult.error(e.getField(), e.getMessage());
        }
    }

    // check business rules and throw domain custom exceptions
    public static void validateOrThrow(String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        // BR-02: prompt must not be blank
        if (isBlank(prompt)) {
            throw new BlankPromptException("prompt",
                    "Question prompt cannot be empty. Please enter a question prompt.");
        }

        // BR-02: model Persian answer must not be blank
        if (isBlank(modelAnswer)) {
            throw new BlankModelAnswerException("modelAnswer",
                    "Model Persian answer cannot be empty. Please enter the required correct Persian answer.");
        }

        String normalizedModel = TextNormalizer.normalize(modelAnswer);
        if (normalizedModel.isEmpty()) {
            throw new BlankModelAnswerException("modelAnswer",
                    "Model Persian answer contains only ignorable characters. Please enter a valid Persian answer.");
        }

        // BR-03: alternative answers must not be blank or duplicate
        if (alternatives == null || alternatives.isEmpty()) {
            return;
        }

        Set<String> seenNormalized = new HashSet<>();
        for (int i = 0; i < alternatives.size(); i++) {
            AlternativePersianTyping alt = alternatives.get(i);
            if (alt == null || isBlank(alt.getAlternativeText())) {
                throw new BlankAlternativeAnswerException("alternativeAnswers",
                        "Alternative answer " + (i + 1) + " cannot be blank. Enter text for every alternative or remove it.");
            }

            String rawText = alt.getAlternativeText().trim();
            String normalizedAlt = TextNormalizer.normalize(rawText);
            if (normalizedAlt.isEmpty()) {
                throw new BlankAlternativeAnswerException("alternativeAnswers",
                        "Alternative answer \"" + rawText + "\" contains only ignorable characters.");
            }

            // Check if alternative duplicates the model answer
            if (normalizedAlt.equals(normalizedModel)) {
                throw new DuplicateAcceptedAnswerException("alternativeAnswers",
                        "Alternative answer \"" + rawText + "\" is equivalent to the model answer after normalization.");
            }

            // Check if alternative duplicates another alternative
            if (seenNormalized.contains(normalizedAlt)) {
                throw new DuplicateAcceptedAnswerException("alternativeAnswers",
                        "Duplicate alternative answer found: \"" + rawText + "\". All accepted answers must be distinct.");
            }
            seenNormalized.add(normalizedAlt);
        }
    }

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
