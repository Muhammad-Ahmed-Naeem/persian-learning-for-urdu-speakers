package com.persianlearning.business.evaluation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BleuCalculator (UC-11 - Evaluation Engine).
 * Covers tokenization, n-gram orders 1-4, add-one smoothing, brevity penalty,
 * multiple references, empty/blank inputs, and score clamping (0 to 100).
 */
public class BleuCalculatorTest {

    // ==========================================
    // 1. Tokenization Tests (FR-TE-01)
    // ==========================================

    @Test
    @DisplayName("FR-TE-01: Null and empty text produces empty tokens list")
    public void testTokenizeEmptyOrNull() {
        // null ya empty string pe empty tokens list milni chahiye
        assertTrue(BleuCalculator.tokenize(null).isEmpty());
        assertTrue(BleuCalculator.tokenize("").isEmpty());
        assertTrue(BleuCalculator.tokenize("   \t \n ").isEmpty());
    }

    @Test
    @DisplayName("FR-TE-01: Tokenize Persian sentence splits words correctly")
    public void testTokenizePersianSentence() {
        // Urdu/Persian sentence whitespace par words mein break hona chahiye
        List<String> tokens = BleuCalculator.tokenize("من به دانشگاه می‌روم");
        assertFalse(tokens.isEmpty());
        assertTrue(tokens.contains("دانشگاه"));
    }

    // ==========================================
    // 2. Sentence BLEU Single Reference (FR-TE-02 - FR-TE-06)
    // ==========================================

    @Test
    @DisplayName("FR-TE-08: Empty or blank candidate receives score of zero")
    public void testCalculateSentenceBleuEmptyCandidate() {
        // blank ya empty candidate ka score 0.0 hona chahiye (no division by zero)
        assertEquals(0.0, BleuCalculator.calculateSentenceBleu("", "میں یونیورسٹی جاتا ہوں"), 0.001);
        assertEquals(0.0, BleuCalculator.calculateSentenceBleu("   ", "میں یونیورسٹی جاتا ہوں"), 0.001);
        assertEquals(0.0, BleuCalculator.calculateSentenceBleu(null, "میں یونیورسٹی جاتا ہوں"), 0.001);
    }

    @Test
    @DisplayName("FR-TE-08: Empty or blank reference receives score of zero")
    public void testCalculateSentenceBleuEmptyReference() {
        assertEquals(0.0, BleuCalculator.calculateSentenceBleu("میں یونیورسٹی جاتا ہوں", ""), 0.001);
        assertEquals(0.0, BleuCalculator.calculateSentenceBleu("میں یونیورسٹی جاتا ہوں", null), 0.001);
    }

    @Test
    @DisplayName("FR-TE-02: Exact match candidate and reference produces high BLEU score near 1.0")
    public void testCalculateSentenceBleuExactMatch() {
        // exact match hone par brevity penalty 1 hoti hai aur precision maximum hoti hai
        String text = "میں ایک طالب علم ہوں";
        double bleu = BleuCalculator.calculateSentenceBleu(text, text);
        assertTrue(bleu > 0.8, "Exact match should yield high BLEU score");
        assertTrue(bleu <= 1.0, "Score must not exceed 1.0");
    }

    @Test
    @DisplayName("FR-TE-05: Brevity penalty penalizes candidate shorter than reference")
    public void testBrevityPenaltyApplied() {
        // shorter candidate par brevity penalty apply hoti hai
        String reference = "من ہر روز صبح سویرے یونیورسٹی جاتا ہوں اور پڑھتا ہوں";
        String candidateShort = "میں جاتا ہوں";
        String candidateFull = "من ہر روز صبح سویرے یونیورسٹی جاتا ہوں اور پڑھتا ہوں";

        double bleuShort = BleuCalculator.calculateSentenceBleu(candidateShort, reference);
        double bleuFull = BleuCalculator.calculateSentenceBleu(candidateFull, reference);

        assertTrue(bleuShort < bleuFull, "Shorter candidate should be penalized by brevity penalty");
    }

    @Test
    @DisplayName("FR-TE-03 & FR-TE-04: Single-word candidate uses max order 1 without crash")
    public void testSingleWordCandidate() {
        // single-word candidate par N=1 hoga aur add-one smoothing safe rahegi
        double score = BleuCalculator.calculateSentenceBleu("کتاب", "یہ کتاب ہے");
        assertTrue(score >= 0.0 && score <= 1.0);
    }

    // ==========================================
    // 3. Multi-Reference Evaluate Method (FR-TE-07)
    // ==========================================

    @Test
    @DisplayName("FR-TE-07: Evaluate returns highest percentage among accepted translations")
    public void testEvaluateMultipleReferences() {
        String candidate = "میں جامعہ جاتا ہوں";
        List<String> references = Arrays.asList(
                "وہ اسکول جاتا ہے",
                "میں یونیورسٹی جاتا ہوں",
                "میں جامعہ جاتا ہوں" // exact match yahan hai
        );

        double score = BleuCalculator.evaluate(candidate, references);
        assertTrue(score > 70.0, "Should match against the closest accepted translation and produce high percentage");
        assertTrue(score <= 100.0, "Percentage must remain within 100");
    }

    @Test
    @DisplayName("FR-TE-07: Evaluate with empty candidate or empty references returns 0.0")
    public void testEvaluateEmptyInputs() {
        assertEquals(0.0, BleuCalculator.evaluate("", Arrays.asList("ترجمہ")), 0.001);
        assertEquals(0.0, BleuCalculator.evaluate(null, Arrays.asList("ترجمہ")), 0.001);
        assertEquals(0.0, BleuCalculator.evaluate("ترجمہ", Collections.emptyList()), 0.001);
        assertEquals(0.0, BleuCalculator.evaluate("ترجمہ", null), 0.001);
    }
}
