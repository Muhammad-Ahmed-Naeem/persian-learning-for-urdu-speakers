package com.persianlearning.business.validation;

import com.persianlearning.model.MatchingPair;

import java.util.List;

// UC-06 Matching Validator - Member 2
public class MatchingValidator {

    public static ValidationResult validate(String prompt, List<MatchingPair> pairs) {
        // TODO (Member 2):
        // 1. check prompt is not null or empty
        // 2. ensure at least 2 pairs exist
        // 3. check neither the left item nor the right item is blank
        // 4. check for duplicate or conflicting pairs to avoid ambiguity
        // return ValidationResult.error("field", "message") or ValidationResult.ok()

        return ValidationResult.ok();
    }
}
