package com.persianlearning.business.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Structural test suite for ContentValidator (UC-03 - Iteration 1).
 * Tests Node Coverage, Edge Coverage, Edge-Pair Coverage, and Persian/Urdu Unicode boundary cases.
 */
public class ContentValidatorTest {

    private ContentValidator validator;

    @BeforeEach
    public void setUp() {
        validator = new ContentValidator();
    }

    // ==========================================
    // 1. Node & Edge Coverage: Blank Cases
    // ==========================================

    @Test
    @DisplayName("Null content fails")
    public void testNullContentFails() {
        ValidationResult result = validator.validateContent(null);
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
        assertEquals("Content cannot be empty.", result.getMessage());
    }

    @Test
    @DisplayName("Empty string fails")
    public void testEmptyContentFails() {
        ValidationResult result = validator.validateContent("");
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
    }

    @Test
    @DisplayName("Whitespace-only content fails")
    public void testWhitespaceContentFails() {
        ValidationResult result = validator.validateContent("   \t\n\r ");
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
    }

    @Test
    @DisplayName("Invisible format chars and non-breaking spaces only fail")
    public void testInvisibleCharactersOnlyFails() {
        ValidationResult result = validator.validateContent("\u00A0\u200C");
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
    }

    // ===================================================
    // 2. Node & Edge Coverage: Length Boundary Cases
    // ===================================================

    @Test
    @DisplayName("Content exceeding 5000 characters fails")
    public void testContentExceedingMaxLengthFails() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5001; i++) {
            sb.append("A");
        }
        ValidationResult result = validator.validateContent(sb.toString());
        assertFalse(result.isValid());
        assertEquals("content", result.getField());
        assertTrue(result.getMessage().contains("Maximum 5000 characters allowed"));
    }

    @Test
    @DisplayName("Content exactly 5000 characters passes (Upper Boundary)")
    public void testContentExactlyMaxLengthPasses() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            sb.append("م");
        }
        ValidationResult result = validator.validateContent(sb.toString());
        assertTrue(result.isValid());
    }

    @Test
    @DisplayName("Content with 1 non-blank character passes (Lower Boundary)")
    public void testContentSingleCharacterPasses() {
        ValidationResult result = validator.validateContent("آ");
        assertTrue(result.isValid());
    }

    // ===================================================
    // 3. Persian & Urdu Content with Special Formatting
    // ===================================================

    @Test
    @DisplayName("Valid Persian text with ZWNJ passes")
    public void testPersianTextWithZwnjPasses() {
        String persian = "این بخش شامل اهداف آموزشی درس اول می‌باشد.";
        ValidationResult result = validator.validateContent(persian);
        assertTrue(result.isValid());
    }

    @Test
    @DisplayName("Valid Urdu instructional text passes")
    public void testUrduInstructionalContentPasses() {
        String urdu = "اس سبق میں ہم فارسی کے بنیادی کلمات اور ان کا روزمرہ زندگی میں استعمال سیکھیں گے۔";
        ValidationResult result = validator.validateContent(urdu);
        assertTrue(result.isValid());
    }
}
