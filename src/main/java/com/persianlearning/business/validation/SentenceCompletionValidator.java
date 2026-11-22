package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeCompletion;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SentenceCompletionValidator {

    private static final String BLANK_MARKER = "___";
    private static final int MAX_ALTERNATIVE_LENGTH = 255;

    public static ValidationResult validate(String prompt, String sentence, String modelCompletion,
            List<AlternativeCompletion> alternatives) {
        try {
            validateFields(prompt, sentence, modelCompletion, alternatives);
            return ValidationResult.ok();
        } catch (InvalidSentenceCompletionException error) {
            // Field aur msg ko ValidationResult mein dubara bhejo.
            return ValidationResult.error(error.field, error.getMessage());
        }
    }

    private static void validateFields(String prompt, String sentence, String modelCompletion,
            List<AlternativeCompletion> alternatives)
            throws InvalidSentenceCompletionException {
        if (withoutPadding(prompt).isEmpty()) {
            throw new InvalidSentenceCompletionException("prompt", "Enter a question prompt.");
        }
        if (withoutPadding(sentence).isEmpty()) {
            throw new InvalidSentenceCompletionException("sentence", "Enter an incomplete sentence.");
        }
        if (!sentence.contains(BLANK_MARKER)) {
            throw new InvalidSentenceCompletionException("sentence", "Mark the missing text with ___.");
        }

        String modelAnswer = withoutPadding(modelCompletion);
        if (modelAnswer.isEmpty()) {
            throw new InvalidSentenceCompletionException("modelCompletion", "Enter the model completion.");
        }
        if (alternatives == null) {
            return;
        }

        // Model jawab bhi accepted jawabon mein shamil hai.
        Set<String> acceptedAnswers = new HashSet<>();
        acceptedAnswers.add(modelAnswer);
        for (AlternativeCompletion alternative : alternatives) {
            String text = null;
            if (alternative != null) {
                text = alternative.getAlternativeText();
            }
            String answer = withoutPadding(text);
            if (answer.isEmpty()) {
                throw new InvalidSentenceCompletionException("alternatives",
                        "Enter text for each alternative completion.");
            }
            // Database mein aik alternative ki had 255 characters hai.
            if (text.codePointCount(0, text.length()) > MAX_ALTERNATIVE_LENGTH) {
                throw new InvalidSentenceCompletionException("alternatives",
                        "Each alternative completion must be 255 characters or fewer.");
            }
            if (!acceptedAnswers.add(answer)) {
                throw new InvalidSentenceCompletionException("alternatives",
                        "Each accepted completion must be different.");
            }
        }
    }

    // Sirf muqable ke liye kinare saaf karo, asal matn wahi rahega.
    private static String withoutPadding(String text) {
        if (text == null) {
            return "";
        }

        int start = 0;
        int end = text.length();
        while (start < end) {
            int codePoint = text.codePointAt(start);
            if (!isPadding(codePoint)) {
                break;
            }
            start += Character.charCount(codePoint);
        }
        while (start < end) {
            int codePoint = text.codePointBefore(end);
            if (!isPadding(codePoint)) {
                break;
            }
            end -= Character.charCount(codePoint);
        }
        return text.substring(start, end);
    }

    private static boolean isPadding(int codePoint) {
        return Character.isWhitespace(codePoint)
                || Character.isSpaceChar(codePoint)
                || Character.getType(codePoint) == Character.FORMAT;
    }

    private static final class InvalidSentenceCompletionException extends Exception {
        private static final long serialVersionUID = 1L;
        private final String field;

        private InvalidSentenceCompletionException(String field, String message) {
            super(message);
            this.field = field;
        }
    }
}
