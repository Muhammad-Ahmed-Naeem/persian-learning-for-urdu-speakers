package com.persianlearning.business.validation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.BlankSourceTextException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.dto.AlternativeTranslation;

// UC-08 Translation Validator - Member 4
public class TranslationValidator {

    public static void validate(String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        if (isBlank(prompt)) {
            throw new BlankPromptException("prompt", "Prompt cannot be blank. Enter the question prompt and try again.");
        }
        if (isBlank(sourceText)) {
            throw new BlankSourceTextException("sourceText", "Source text cannot be blank. Enter the source sentence and try again.");
        }
        if (isBlank(modelTranslation)) {
            throw new BlankModelAnswerException("modelTranslation", "Model translation cannot be blank. Enter the required translation and try again.");
        }
        if (alternatives == null || alternatives.isEmpty()) {
            return;
        }
        Set<String> seen = new HashSet<String>();
        String normalizedModel = normalize(modelTranslation);
        for (AlternativeTranslation alt : alternatives) {
            if (alt == null || isBlank(alt.getAlternativeText())) {
                throw new BlankModelAnswerException("alternativeTranslation", "An accepted translation cannot be blank. Enter text for every alternative and try again.");
            }
            String text = alt.getAlternativeText();
            String normalized = normalize(text);
            if (normalized.equals(normalizedModel) || !seen.add(normalized)) {
                throw new DuplicateAcceptedAnswerException("alternativeTranslation", "The accepted translation \"" + text.trim() + "\" is repeated. Remove the duplicate and try again.");
            }
        }
    }

    private static String normalize(String s) {
        if (s == null) return "";
        return s.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    public static boolean isBlank(String text) {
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
