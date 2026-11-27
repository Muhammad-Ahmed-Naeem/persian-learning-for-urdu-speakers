package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.BlankSourceTextException;
import com.persianlearning.business.exception.BusinessException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.dto.AlternativeTranslation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Structural test suite for TranslationValidator (UC-08 - Member 4).
 * Covers Node Coverage, Edge Coverage, Edge-Pair Coverage, and RTL/Unicode character handling.
 */
public class TranslationValidatorTest {

    private String validPrompt;
    private String validSource;
    private String validModel;
    private List<AlternativeTranslation> alternatives;

    @BeforeEach
    public void setUp() {
        validPrompt = "این جمله را به اردو ترجمه کنید:";
        validSource = "من به دانشگاه می‌روم.";
        validModel = "میں یونیورسٹی جاتا ہوں۔";
        alternatives = new ArrayList<>();
    }

    @AfterEach
    public void tearDown() {
        validPrompt = null;
        validSource = null;
        validModel = null;
        alternatives = null;
    }

    // ==========================================
    // 1. Prompt Validation (Node & Edge Coverage)
    // ==========================================

    @Test
    @DisplayName("Null prompt fails with error on prompt field")
    public void testNullPromptFails() {
        BusinessException error = expect(BlankPromptException.class, "prompt",
                null, validSource, validModel, alternatives);
        assertNotNull(error.getMessage());
    }

    @Test
    @DisplayName("Empty string prompt fails")
    public void testEmptyPromptFails() {
        expect(BlankPromptException.class, "prompt", "", validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Whitespace-only prompt fails")
    public void testWhitespacePromptFails() {
        expect(BlankPromptException.class, "prompt", "   \t \n ", validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Non-breaking space / format character only prompt fails")
    public void testInvisibleCharactersOnlyPromptFails() {
        expect(BlankPromptException.class, "prompt", "\u00A0\u200C", validSource, validModel, alternatives);
    }

    // ===============================================
    // 2. Source Text Validation (Node & Edge Coverage)
    // ===============================================

    @Test
    @DisplayName("Null source text fails with error on sourceText field")
    public void testNullSourceTextFails() {
        BusinessException error = expect(BlankSourceTextException.class, "sourceText",
                validPrompt, null, validModel, alternatives);
        assertNotNull(error.getMessage());
    }

    @Test
    @DisplayName("Empty source text fails")
    public void testEmptySourceTextFails() {
        expect(BlankSourceTextException.class, "sourceText", validPrompt, "", validModel, alternatives);
    }

    @Test
    @DisplayName("Whitespace-only source text fails")
    public void testWhitespaceSourceTextFails() {
        expect(BlankSourceTextException.class, "sourceText", validPrompt, "   \t ", validModel, alternatives);
    }

    @Test
    @DisplayName("Format char only source text fails")
    public void testFormatCharSourceTextFails() {
        expect(BlankSourceTextException.class, "sourceText", validPrompt, "\u200C", validModel, alternatives);
    }

    // =====================================================
    // 3. Model Translation Validation (Node & Edge Coverage)
    // =====================================================

    @Test
    @DisplayName("Null model translation fails with error on modelTranslation field")
    public void testNullModelTranslationFails() {
        BusinessException error = expect(BlankModelAnswerException.class, "modelTranslation",
                validPrompt, validSource, null, alternatives);
        assertNotNull(error.getMessage());
    }

    @Test
    @DisplayName("Empty model translation fails")
    public void testEmptyModelTranslationFails() {
        expect(BlankModelAnswerException.class, "modelTranslation", validPrompt, validSource, "", alternatives);
    }

    @Test
    @DisplayName("Whitespace-only model translation fails")
    public void testWhitespaceModelTranslationFails() {
        expect(BlankModelAnswerException.class, "modelTranslation", validPrompt, validSource, "   ", alternatives);
    }

    // =========================================================
    // 4. Valid Base Cases (Null or Empty Alternatives)
    // =========================================================

    @Test
    @DisplayName("Valid prompt, source, and model with null alternatives passes")
    public void testNullAlternativesPasses() {
        accept(validPrompt, validSource, validModel, null);
    }

    @Test
    @DisplayName("Valid prompt, source, and model with empty alternatives passes")
    public void testEmptyAlternativesPasses() {
        accept(validPrompt, validSource, validModel, Collections.emptyList());
    }

    // =========================================================
    // 5. Alternative Translations Validation (Node, Edge, Edge-Pair)
    // =========================================================

    @Test
    @DisplayName("Null AlternativeTranslation item inside list fails")
    public void testNullAlternativeItemFails() {
        alternatives.add(null);
        expect(BlankModelAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Null text inside AlternativeTranslation item fails")
    public void testNullTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", null, 0));
        expect(BlankModelAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Empty text inside AlternativeTranslation item fails")
    public void testEmptyTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "", 0));
        expect(BlankModelAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Whitespace text inside AlternativeTranslation item fails")
    public void testWhitespaceTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "   ", 0));
        expect(BlankModelAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Single valid alternative translation passes")
    public void testSingleValidAlternativePasses() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        accept(validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Alternative duplicate of model translation fails (exact match)")
    public void testAlternativeDuplicateOfModelFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", validModel, 0));
        BusinessException error = expect(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
        assertTrue(error.getMessage().contains(validModel));
        assertTrue(error.getMessage().toLowerCase().contains("repeated"));
    }

    @Test
    @DisplayName("Alternative duplicate of model translation fails (trimmed match)")
    public void testAlternativeDuplicateOfModelWithWhitespaceFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "  " + validModel + "   ", 0));
        expect(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Multiple distinct alternatives pass")
    public void testMultipleDistinctAlternativesPass() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "میں یونیورسٹی جا رہا ہوں۔", 1));
        alternatives.add(new AlternativeTranslation("alt-3", "q-1", "میرا سفر یونیورسٹی کی طرف ہے۔", 2));

        accept(validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Duplicate alternatives within same question fails")
    public void testDuplicateAlternativesFail() {
        String repeated = "میں جامعہ جاتا ہوں۔";
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", repeated, 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", repeated, 1));

        BusinessException error = expect(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
        assertTrue(error.getMessage().contains(repeated));
        assertTrue(error.getMessage().toLowerCase().contains("repeated"));
    }

    @Test
    @DisplayName("Duplicate alternatives with differing spaces fails")
    public void testDuplicateAlternativesDifferingWhitespaceFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "  میں   جامعہ جاتا ہوں۔ ", 1));

        expect(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    // =========================================================
    // 6. Character Preservation / Unicode / RTL Tests
    // =========================================================

    @Test
    @DisplayName("Persian text with ZWNJ (Zero-Width Non-Joiner) is valid and preserved")
    public void testPersianWithZwnjPreserved() {
        String persianText = "او کتاب می‌خواند"; // contains \u200C
        String urduText = "وہ کتاب پڑھتا ہے۔";

        accept("ترجمه کنید", persianText, urduText, null);
    }

    @Test
    @DisplayName("Persian and Urdu text with Eastern Arabic-Indic digits is valid")
    public void testTextWithEasternDigits() {
        String persianText = "من ۲۵ سال دارم.";
        String urduText = "میری عمر ۲۵ سال ہے۔";

        accept("ترجمه", persianText, urduText, null);
    }

    // =========================================================
    // 7. Edge-Pair Coverage Combinations
    // =========================================================

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt null")
    public void testEdgePairValidAltFollowedByNullAlt() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(null);

        expect(BlankModelAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt duplicate of model")
    public void testEdgePairValidAltFollowedByModelDuplicate() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", validModel, 1));

        expect(DuplicateAcceptedAnswerException.class, "alternativeTranslation",
                validPrompt, validSource, validModel, alternatives);
    }

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt distinct valid")
    public void testEdgePairTwoValidAlts() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "متبادل دوم", 1));

        accept(validPrompt, validSource, validModel, alternatives);
    }

    private BusinessException expect(Class<? extends BusinessException> type, String field,
            String prompt, String source, String model, List<AlternativeTranslation> alts) {
        BusinessException error = assertThrows(type,
                () -> TranslationValidator.validate(prompt, source, model, alts));
        assertEquals(field, error.getField());
        assertNotNull(error.getMessage());
        assertFalse(error.getMessage().trim().isEmpty());
        return error;
    }

    private void accept(String prompt, String source, String model, List<AlternativeTranslation> alts) {
        assertDoesNotThrow(() -> TranslationValidator.validate(prompt, source, model, alts));
    }
}
