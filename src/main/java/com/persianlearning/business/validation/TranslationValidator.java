package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeTranslation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// UC-08 Translation Validator - Member 4
public class TranslationValidator {

    public static ValidationResult validate(String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        if (isBlank(prompt)) {
            return ValidationResult.error("prompt", "Prompt cannot be blank. Please enter a question prompt.");
        }

        if (isBlank(sourceText)) {
            return ValidationResult.error("sourceText", "Source text cannot be blank. Please enter the source sentence.");
        }

        if (isBlank(modelTranslation)) {
            return ValidationResult.error("modelTranslation", "Model translation cannot be blank. Please provide the required translation.");
        }

        if (alternatives != null && !alternatives.isEmpty()) {
            Set<String> seen = new HashSet<>();
            String normalizedModel = normalize(modelTranslation);

            for (AlternativeTranslation alt : alternatives) {
                if (alt == null || isBlank(alt.getAlternativeText())) {
                    return ValidationResult.error("alternativeTranslation", "Alternative translation cannot be blank.");
                }

                String text = alt.getAlternativeText();
                String normalized = normalize(text);

                if (normalized.equals(normalizedModel)) {
                    return ValidationResult.error("alternativeTranslation",
                            "Alternative translation cannot be identical to the required model translation.");
                }

                if (!seen.add(normalized)) {
                    return ValidationResult.error("alternativeTranslation",
                            "Duplicate alternative translation found: \"" + text.trim() + "\". Each accepted alternative must be distinct.");
                }
            }
        }

        return ValidationResult.ok();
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
