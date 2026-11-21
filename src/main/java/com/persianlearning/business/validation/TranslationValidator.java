package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeTranslation;

import java.util.List;

// UC-08 Translation Validator - Member 4
public class TranslationValidator {

    public static ValidationResult validate(String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        // TODO (Member 4):
        // 1. check source text is not blank
        // 2. check required model translation is not blank
        // 3. make sure alternative translations are non-blank and not duplicate
        // 4. make sure text in Persian/Urdu is saved properly without character issues
        // return ValidationResult.error("field", "message") or ValidationResult.ok()

        return ValidationResult.ok();
    }
}
