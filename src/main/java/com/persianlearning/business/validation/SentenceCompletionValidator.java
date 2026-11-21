package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeCompletion;

import java.util.List;

// UC-07 Sentence Completion Validator - Member 3
public class SentenceCompletionValidator {

    public static ValidationResult validate(String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        // TODO (Member 3):
        // 1. check incomplete sentence is not blank
        // 2. verify sentence contains the blank marker '___'
        // 3. check required model completion is not blank
        // 4. make sure alternative completions are non-blank and not duplicate
        // return ValidationResult.error("field", "message") or ValidationResult.ok()

        return ValidationResult.ok();
    }
}
