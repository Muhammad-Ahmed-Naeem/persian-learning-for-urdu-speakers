package com.persianlearning.business.validation;

import com.persianlearning.model.McqOption;

import java.util.List;

// UC-05 MCQ Validator - Ahmed Naeem
public class McqValidator {

    public static ValidationResult validate(String prompt, List<McqOption> options) {
        // TODO (Ahmed Naeem):
        // 1. check prompt is not null or blank
        // 2. ensure options list has at least 2 non-blank options
        // 3. ensure exactly one option is marked correct
        // 4. check for duplicate option texts
        // return ValidationResult.error("field", "message") or ValidationResult.ok()

        return ValidationResult.ok();
    }
}
