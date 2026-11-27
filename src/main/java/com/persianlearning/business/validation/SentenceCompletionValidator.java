package com.persianlearning.business.validation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.business.exception.IncompleteSentenceException;
import com.persianlearning.business.exception.MissingBlankMarkerException;
import com.persianlearning.dto.AlternativeCompletion;

public class SentenceCompletionValidator {

    private static final String BLANK_MARKER = "___";
    private static final int MAX_ALTERNATIVE_LENGTH = 255;

    public static void validate(String prompt, String sentence, String modelCompletion,
            List<AlternativeCompletion> alternatives) {
        try {
            validateFields(prompt, sentence, modelCompletion, alternatives);
        } catch (InvalidSentenceCompletionException error) {
            throw asBusinessException(error);
        }
    }

    private static RuntimeException asBusinessException(InvalidSentenceCompletionException error) {
        String field = error.field;
        String message = error.getMessage();
        if ("prompt".equals(field)) {
            return new BlankPromptException(field, "Prompt cannot be blank. Enter the question prompt and try again.");
        }
        if ("sentence".equals(field) && message.contains("___")) {
            return new MissingBlankMarkerException(field, "The incomplete sentence must contain ___. Mark the missing text and try again.");
        }
        if ("sentence".equals(field)) {
            return new IncompleteSentenceException(field, "The incomplete sentence cannot be blank. Enter the sentence and mark the gap with ___.");
        }
        if ("modelCompletion".equals(field)) {
            return new BlankModelAnswerException(field, "The model completion cannot be blank. Enter the required completion and try again.");
        }
        if (message.contains("different")) {
            return new DuplicateAcceptedAnswerException(field, "That accepted completion is repeated. Remove the duplicate and try again.");
        }
        return new BlankModelAnswerException(field, "An accepted completion cannot be blank. Enter text for every alternative and try again.");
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
