package com.persianlearning.business.evaluation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LevenshteinCalculator (UC-11 - Evaluation Engine).
 * Covers edit distance calculation, normalized similarity formula,
 * Arabic/Persian character normalization, empty inputs, and multi-answer evaluation.
 */
public class LevenshteinCalculatorTest {

    // ==========================================
    // 1. Edit Distance Tests (FR-PE-02)
    // ==========================================

    @Test
    @DisplayName("FR-PE-02: Edit distance between identical strings is zero")
    public void testEditDistanceIdentical() {
        assertEquals(0, LevenshteinCalculator.computeEditDistance("کتاب", "کتاب"));
        assertEquals(0, LevenshteinCalculator.computeEditDistance("", ""));
    }

    @Test
    @DisplayName("FR-PE-02: Edit distance with single character insertion, deletion, substitution")
    public void testEditDistanceSingleOps() {
        // insertion: 'کتاب' se 'کتابی' -> distance 1
        assertEquals(1, LevenshteinCalculator.computeEditDistance("کتاب", "کتابی"));
        // deletion: 'دانشگاه' se 'دانشگا' -> distance 1
        assertEquals(1, LevenshteinCalculator.computeEditDistance("دانشگاه", "دانشگا"));
        // substitution: 'گربه' se 'بربه' -> distance 1
        assertEquals(1, LevenshteinCalculator.computeEditDistance("گربه", "بربه"));
    }

    @Test
    @DisplayName("FR-PE-02: Edit distance against empty string equals other string length")
    public void testEditDistanceEmptyString() {
        assertEquals(4, LevenshteinCalculator.computeEditDistance("کتاب", ""));
        assertEquals(3, LevenshteinCalculator.computeEditDistance("", "قلم"));
    }

    // ==========================================
    // 2. Normalized Similarity Tests (FR-PE-03, FR-PE-05, FR-PE-06)
    // ==========================================

    @Test
    @DisplayName("FR-PE-05: Exact normalized match produces similarity 1.0 (100%)")
    public void testNormalizedSimilarityExactMatch() {
        // exact match par similarity 1.0 aani chahiye
        assertEquals(1.0, LevenshteinCalculator.computeNormalizedSimilarity("من می‌روم", "من می‌روم"), 0.001);
    }

    @Test
    @DisplayName("FR-PE-06: Unanswered / empty response receives 0.0 similarity")
    public void testNormalizedSimilarityEmptyResponse() {
        assertEquals(0.0, LevenshteinCalculator.computeNormalizedSimilarity("", "کتاب"), 0.001);
        assertEquals(0.0, LevenshteinCalculator.computeNormalizedSimilarity("   ", "کتاب"), 0.001);
        assertEquals(0.0, LevenshteinCalculator.computeNormalizedSimilarity(null, "کتاب"), 0.001);
    }

    @Test
    @DisplayName("FR-PE-01: Equivalent Arabic and Persian letters normalize and match perfectly")
    public void testNormalizedSimilarityWithArabicPersianEquivalence() {
        // Arabic kaf (\u0643) vs Persian kaf (\u06A9) TextNormalizer se match hote hain
        String arabicKaf = "كتاب";
        String persianKaf = "کتاب";
        double sim = LevenshteinCalculator.computeNormalizedSimilarity(arabicKaf, persianKaf);
        assertEquals(1.0, sim, 0.001, "Arabic and Persian kaf should normalize and match as 1.0");
    }

    @Test
    @DisplayName("FR-PE-03: Formula max(0, 1 - editDistance / maxLen) calculates accurately")
    public void testNormalizedSimilarityFormulaCalculation() {
        // "کتاب" (len 4), "کتابی" (len 5), edit distance = 1
        // similarity = 1 - (1 / 5) = 0.8
        double sim = LevenshteinCalculator.computeNormalizedSimilarity("کتاب", "کتابی");
        assertEquals(0.8, sim, 0.001);
    }

    // ==========================================
    // 3. Multi-Answer Evaluate Method (FR-PE-04)
    // ==========================================

    @Test
    @DisplayName("FR-PE-04: Evaluate against multiple accepted answers retains highest percentage")
    public void testEvaluateMultipleAcceptedAnswers() {
        String learnerResponse = "دانشجو";
        List<String> accepted = Arrays.asList(
                "استاد",
                "معلم",
                "دانشجو" // exact match yahan hai
        );

        double score = LevenshteinCalculator.evaluate(learnerResponse, accepted);
        assertEquals(100.0, score, 0.001, "Exact match should give 100%");
    }

    @Test
    @DisplayName("FR-PE-04: Evaluate with empty response or accepted answers returns 0.0")
    public void testEvaluateEmptyInputs() {
        assertEquals(0.0, LevenshteinCalculator.evaluate("", Arrays.asList("پاسخ")), 0.001);
        assertEquals(0.0, LevenshteinCalculator.evaluate(null, Arrays.asList("پاسخ")), 0.001);
        assertEquals(0.0, LevenshteinCalculator.evaluate("پاسخ", Collections.emptyList()), 0.001);
        assertEquals(0.0, LevenshteinCalculator.evaluate("پاسخ", null), 0.001);
    }
}
