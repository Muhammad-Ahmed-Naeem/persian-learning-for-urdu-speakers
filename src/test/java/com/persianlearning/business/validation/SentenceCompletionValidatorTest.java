package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeCompletion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionValidatorTest {

    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL_COMPLETION = "نان";

    @Test
    void acceptsModelCompletionWithoutAlternatives() {
        assertTrue(validate(Collections.emptyList()).isValid());
        assertTrue(validate(null).isValid());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsBlankPrompt(String prompt) {
        assertError("prompt", SentenceCompletionValidator.validate(
                prompt, SENTENCE, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \n", "\u00A0\u200F"})
    void rejectsBlankSentence(String sentence) {
        assertError("sentence", SentenceCompletionValidator.validate(
                PROMPT, sentence, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"من نان می‌خورم.", "من __ می‌خورم."})
    void rejectsSentenceWithoutBlankMarker(String sentence) {
        assertError("sentence", SentenceCompletionValidator.validate(
                PROMPT, sentence, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsMissingModelCompletion(String modelCompletion) {
        assertError("modelCompletion", SentenceCompletionValidator.validate(
                PROMPT, SENTENCE, modelCompletion, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsBlankAlternativeCompletion(String text) {
        assertError("alternatives", validate(Collections.singletonList(alternative(text, 1))));
    }

    @Test
    void rejectsMissingAlternativeRow() {
        assertError("alternatives", validate(Collections.singletonList(null)));
    }

    @Test
    void rejectsDuplicateAlternativesWithDifferentPadding() {
        assertError("alternatives", validate(Arrays.asList(
                alternative("برنج", 1), alternative("\u00A0برنج ", 2))));
    }

    @Test
    void rejectsAlternativeThatRepeatsModelAnswer() {
        assertError("alternatives", validate(Collections.singletonList(alternative(" نان ", 1))));
    }

    @Test
    void acceptsDistinctAlternativesWithoutChangingTheirTextOrOrder() {
        AlternativeCompletion first = alternative(" برنج ", 1);
        AlternativeCompletion second = alternative("سیب", 2);
        List<AlternativeCompletion> alternatives = Collections.unmodifiableList(Arrays.asList(first, second));

        assertTrue(validate(alternatives).isValid());
        assertEquals(Arrays.asList(first, second), alternatives);
        assertEquals(" برنج ", first.getAlternativeText());
        assertEquals("سیب", second.getAlternativeText());
        assertEquals(1, first.getOrderIndex());
        assertEquals(2, second.getOrderIndex());
    }

    @Test
    void checksAlternativeLengthAtDatabaseLimit() {
        String maxLength = String.join("", Collections.nCopies(255, "ا"));

        assertTrue(validate(Collections.singletonList(alternative(maxLength, 1))).isValid());
        assertError("alternatives", validate(Collections.singletonList(alternative(maxLength + "ا", 1))));
    }

    @Test
    void returnsFirstValidationErrorWithItsFieldAndMessage() {
        ValidationResult result = SentenceCompletionValidator.validate(PROMPT, "Missing marker", "",
                Collections.singletonList(alternative("", 1)));

        assertError("sentence", result);
        assertEquals("Mark the missing text with ___.", result.getMessage());
        assertTrue(validate(Collections.emptyList()).isValid());
    }

    private ValidationResult validate(List<AlternativeCompletion> alternatives) {
        return SentenceCompletionValidator.validate(PROMPT, SENTENCE, MODEL_COMPLETION, alternatives);
    }

    private AlternativeCompletion alternative(String text, int orderIndex) {
        return new AlternativeCompletion(null, null, text, orderIndex);
    }

    private void assertError(String field, ValidationResult result) {
        assertFalse(result.isValid());
        assertEquals(field, result.getField());
        assertNotNull(result.getMessage());
        assertFalse(result.getMessage().trim().isEmpty());
    }
}
