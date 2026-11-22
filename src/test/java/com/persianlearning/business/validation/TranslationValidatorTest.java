package com.persianlearning.business.validation;

import com.persianlearning.model.AlternativeTranslation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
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
        ValidationResult result = TranslationValidator.validate(null, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    @DisplayName("Empty string prompt fails")
    public void testEmptyPromptFails() {
        ValidationResult result = TranslationValidator.validate("", validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
    }

    @Test
    @DisplayName("Whitespace-only prompt fails")
    public void testWhitespacePromptFails() {
        ValidationResult result = TranslationValidator.validate("   \t \n ", validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
    }

    @Test
    @DisplayName("Non-breaking space / format character only prompt fails")
    public void testInvisibleCharactersOnlyPromptFails() {
        ValidationResult result = TranslationValidator.validate("\u00A0\u200C", validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
    }

    // ===============================================
    // 2. Source Text Validation (Node & Edge Coverage)
    // ===============================================

    @Test
    @DisplayName("Null source text fails with error on sourceText field")
    public void testNullSourceTextFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, null, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("sourceText", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    @DisplayName("Empty source text fails")
    public void testEmptySourceTextFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, "", validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("sourceText", result.getField());
    }

    @Test
    @DisplayName("Whitespace-only source text fails")
    public void testWhitespaceSourceTextFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, "   \t ", validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("sourceText", result.getField());
    }

    @Test
    @DisplayName("Format char only source text fails")
    public void testFormatCharSourceTextFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, "\u200C", validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("sourceText", result.getField());
    }

    // =====================================================
    // 3. Model Translation Validation (Node & Edge Coverage)
    // =====================================================

    @Test
    @DisplayName("Null model translation fails with error on modelTranslation field")
    public void testNullModelTranslationFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, null, alternatives);
        assertFalse(result.isValid());
        assertEquals("modelTranslation", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    @DisplayName("Empty model translation fails")
    public void testEmptyModelTranslationFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, "", alternatives);
        assertFalse(result.isValid());
        assertEquals("modelTranslation", result.getField());
    }

    @Test
    @DisplayName("Whitespace-only model translation fails")
    public void testWhitespaceModelTranslationFails() {
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, "   ", alternatives);
        assertFalse(result.isValid());
        assertEquals("modelTranslation", result.getField());
    }

    // =========================================================
    // 4. Valid Base Cases (Null or Empty Alternatives)
    // =========================================================

    @Test
    @DisplayName("Valid prompt, source, and model with null alternatives passes")
    public void testNullAlternativesPasses() {
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, null);
        assertTrue(result.isValid());
        assertNull(result.getField());
        assertNull(result.getMessage());
    }

    @Test
    @DisplayName("Valid prompt, source, and model with empty alternatives passes")
    public void testEmptyAlternativesPasses() {
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, Collections.emptyList());
        assertTrue(result.isValid());
    }

    // =========================================================
    // 5. Alternative Translations Validation (Node, Edge, Edge-Pair)
    // =========================================================

    @Test
    @DisplayName("Null AlternativeTranslation item inside list fails")
    public void testNullAlternativeItemFails() {
        alternatives.add(null);
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Null text inside AlternativeTranslation item fails")
    public void testNullTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", null, 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Empty text inside AlternativeTranslation item fails")
    public void testEmptyTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "", 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Whitespace text inside AlternativeTranslation item fails")
    public void testWhitespaceTextAlternativeItemFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "   ", 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Single valid alternative translation passes")
    public void testSingleValidAlternativePasses() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertTrue(result.isValid());
    }

    @Test
    @DisplayName("Alternative duplicate of model translation fails (exact match)")
    public void testAlternativeDuplicateOfModelFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", validModel, 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
        assertTrue(result.getMessage().contains("identical to the required model translation"));
    }

    @Test
    @DisplayName("Alternative duplicate of model translation fails (trimmed match)")
    public void testAlternativeDuplicateOfModelWithWhitespaceFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "  " + validModel + "   ", 0));
        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Multiple distinct alternatives pass")
    public void testMultipleDistinctAlternativesPass() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "میں یونیورسٹی جا رہا ہوں۔", 1));
        alternatives.add(new AlternativeTranslation("alt-3", "q-1", "میرا سفر یونیورسٹی کی طرف ہے۔", 2));

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertTrue(result.isValid());
    }

    @Test
    @DisplayName("Duplicate alternatives within same question fails")
    public void testDuplicateAlternativesFail() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "میں جامعہ جاتا ہوں۔", 1));

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
        assertTrue(result.getMessage().contains("Duplicate alternative translation"));
    }

    @Test
    @DisplayName("Duplicate alternatives with differing spaces fails")
    public void testDuplicateAlternativesDifferingWhitespaceFails() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "میں جامعہ جاتا ہوں۔", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "  میں   جامعہ جاتا ہوں۔ ", 1));

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    // =========================================================
    // 6. Character Preservation / Unicode / RTL Tests
    // =========================================================

    @Test
    @DisplayName("Persian text with ZWNJ (Zero-Width Non-Joiner) is valid and preserved")
    public void testPersianWithZwnjPreserved() {
        String persianText = "او کتاب می‌خواند"; // contains \u200C
        String urduText = "وہ کتاب پڑھتا ہے۔";

        ValidationResult result = TranslationValidator.validate("ترجمه کنید", persianText, urduText, null);
        assertTrue(result.isValid());
    }

    @Test
    @DisplayName("Persian and Urdu text with Eastern Arabic-Indic digits is valid")
    public void testTextWithEasternDigits() {
        String persianText = "من ۲۵ سال دارم.";
        String urduText = "میری عمر ۲۵ سال ہے۔";

        ValidationResult result = TranslationValidator.validate("ترجمه", persianText, urduText, null);
        assertTrue(result.isValid());
    }

    // =========================================================
    // 7. Edge-Pair Coverage Combinations
    // =========================================================

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt null")
    public void testEdgePairValidAltFollowedByNullAlt() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(null);

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt duplicate of model")
    public void testEdgePairValidAltFollowedByModelDuplicate() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", validModel, 1));

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertFalse(result.isValid());
        assertEquals("alternativeTranslation", result.getField());
    }

    @Test
    @DisplayName("Edge-pair: Valid prompt -> Valid source -> Valid model -> First alt valid -> Second alt distinct valid")
    public void testEdgePairTwoValidAlts() {
        alternatives.add(new AlternativeTranslation("alt-1", "q-1", "متبادل اول", 0));
        alternatives.add(new AlternativeTranslation("alt-2", "q-1", "متبادل دوم", 1));

        ValidationResult result = TranslationValidator.validate(validPrompt, validSource, validModel, alternatives);
        assertTrue(result.isValid());
    }
}
