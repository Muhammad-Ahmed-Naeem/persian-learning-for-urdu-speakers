package com.persianlearning.business.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextNormalizerTest {

    @Test
    void normalizesArabicLetterVariantsDiacriticsAndPunctuation() {
        assertEquals("کتاب", TextNormalizer.normalize("كِتاب؟"));
        assertTrue(TextNormalizer.areEquivalent("علي", "علی"));
        assertTrue(TextNormalizer.areEquivalent("كـِتاب", "کتاب"));
    }

    @Test
    void foldsWhitespaceAndUsesPunctuationAsWordBoundaries() {
        assertEquals("سلام دنیا دوست", TextNormalizer.normalize(" «سلام»،\u00A0\t[دنیا]-{دوست}!\n"));
    }

    @Test
    void appliesNfcAndPreservesMeaningfulPersianAndUrduCharacters() {
        assertEquals("آب ٹھنڈا", TextNormalizer.normalize("ا\u0653ب ٹھنڈا"));
        assertEquals("می‌روم", TextNormalizer.normalize("می‌روم"));
        assertFalse(TextNormalizer.areEquivalent("رفت", "رفتند"));
    }

    @Test
    void handlesNullAndEmptyInput() {
        assertEquals("", TextNormalizer.normalize(null));
        assertEquals("", TextNormalizer.normalize(""));
        assertEquals("", TextNormalizer.normalize(" [؟] \u00A0"));
    }
}
