package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BusinessException;
import com.persianlearning.dto.AlternativeCompletion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentenceCompletionValidatorTest {

    private static final String PROMPT = "جملہ مکمل کریں";
    private static final String SENTENCE = "من ___ می‌خورم.";
    private static final String MODEL_COMPLETION = "نان";

    @Test
    void acceptsModelCompletionWithoutAlternatives() {
        assertDoesNotThrow(() -> validate(Collections.emptyList()));
        assertDoesNotThrow(() -> validate(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsBlankPrompt(String prompt) {
        assertError("prompt", () -> SentenceCompletionValidator.validate(
                prompt, SENTENCE, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \n", "\u00A0\u200F"})
    void rejectsBlankSentence(String sentence) {
        assertError("sentence", () -> SentenceCompletionValidator.validate(
                PROMPT, sentence, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"من نان می‌خورم.", "من __ می‌خورم."})
    void rejectsSentenceWithoutBlankMarker(String sentence) {
        assertError("sentence", () -> SentenceCompletionValidator.validate(
                PROMPT, sentence, MODEL_COMPLETION, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsMissingModelCompletion(String modelCompletion) {
        assertError("modelCompletion", () -> SentenceCompletionValidator.validate(
                PROMPT, SENTENCE, modelCompletion, Collections.emptyList()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u00A0\u200F"})
    void rejectsBlankAlternativeCompletion(String text) {
        assertError("alternatives", () -> validate(Collections.singletonList(alternative(text, 1))));
    }

    @Test
    void rejectsMissingAlternativeRow() {
        assertError("alternatives", () -> validate(Collections.singletonList(null)));
    }

    @Test
    void rejectsDuplicateAlternativesWithDifferentPadding() {
        assertError("alternatives", () -> validate(Arrays.asList(
                alternative("برنج", 1), alternative("\u00A0برنج ", 2))));
    }

    @Test
    void rejectsAlternativeThatRepeatsModelAnswer() {
        assertError("alternatives", () -> validate(Collections.singletonList(alternative(" نان ", 1))));
    }

    @Test
    void acceptsDistinctAlternativesWithoutChangingTheirTextOrOrder() {
        AlternativeCompletion first = alternative(" برنج ", 1);
        AlternativeCompletion second = alternative("سیب", 2);
        List<AlternativeCompletion> alternatives = Collections.unmodifiableList(Arrays.asList(first, second));

        assertDoesNotThrow(() -> validate(alternatives));
        assertEquals(Arrays.asList(first, second), alternatives);
        assertEquals(" برنج ", first.getAlternativeText());
        assertEquals("سیب", second.getAlternativeText());
        assertEquals(1, first.getOrderIndex());
        assertEquals(2, second.getOrderIndex());
    }

    @Test
    void checksAlternativeLengthAtDatabaseLimit() {
        String maxLength = String.join("", Collections.nCopies(255, "ا"));

        assertDoesNotThrow(() -> validate(Collections.singletonList(alternative(maxLength, 1))));
        assertError("alternatives", () -> validate(Collections.singletonList(alternative(maxLength + "ا", 1))));
    }

    @Test
    void returnsFirstValidationErrorWithItsFieldAndMessage() {
        BusinessException result = assertError("sentence", () -> SentenceCompletionValidator.validate(PROMPT, "Missing marker", "",
                Collections.singletonList(alternative("", 1))));

        assertTrue(result.getMessage().contains("___"));
        assertTrue(result.getMessage().contains("Mark the missing text"));
        assertDoesNotThrow(() -> validate(Collections.emptyList()));
    }

    private void validate(List<AlternativeCompletion> alternatives) {
        SentenceCompletionValidator.validate(PROMPT, SENTENCE, MODEL_COMPLETION, alternatives);
    }

    private AlternativeCompletion alternative(String text, int orderIndex) {
        return new AlternativeCompletion(null, null, text, orderIndex);
    }

    private BusinessException assertError(String field, Runnable check) {
        BusinessException error = assertThrows(BusinessException.class, check::run);
        assertEquals(field, error.getField());
        assertNotNull(error.getMessage());
        assertFalse(error.getMessage().trim().isEmpty());
        return error;
    }
}
