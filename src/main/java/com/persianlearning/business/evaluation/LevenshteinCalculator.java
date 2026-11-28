package com.persianlearning.business.evaluation;

import java.util.List;

// UC-11: Persian-Typing Evaluation Helper
// Calculates normalized Levenshtein similarity according to SRS Section 5.8
public class LevenshteinCalculator {

    private LevenshteinCalculator() {
    }

    // UC-11: FR-PE-02 compute edit distance between two strings using dynamic programming
    public static int computeEditDistance(String s1, String s2) {
        // TODO: UC-11 implement classic Wagner-Fischer edit distance algorithm
        return 0;
    }

    // UC-11: FR-PE-03 compute normalized similarity in range zero to one
    public static double computeNormalizedSimilarity(String response, String acceptedAnswer) {
        // TODO: UC-11 normalize strings using TextNormalizer
        // Check for empty response (FR-PE-06 receives zero)
        // Check for exact normalized match (FR-PE-05 receives 1.0)
        // Calculate max(0, 1 - editDistance / max(responseLength, acceptedAnswerLength))
        return 0.0;
    }

    // UC-11: FR-PE-04 evaluate response against all accepted Persian answers and return highest percentage
    public static double evaluate(String response, List<String> acceptedAnswers) {
        // TODO: UC-11 evaluate normalized similarity against each accepted answer and retain maximum
        return 0.0;
    }
}
