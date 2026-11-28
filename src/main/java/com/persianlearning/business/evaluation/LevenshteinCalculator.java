package com.persianlearning.business.evaluation;

import com.persianlearning.business.validation.TextNormalizer;

import java.util.List;

// UC-11: Persian-Typing Evaluation Helper
// Calculates normalized Levenshtein similarity according to SRS Section 5.8
public class LevenshteinCalculator {

    private LevenshteinCalculator() {
        // utility class hai, instance create nahi karna
    }

    // UC-11: FR-PE-02 compute edit distance between two strings using dynamic programming
    public static int computeEditDistance(String s1, String s2) {
        if (s1 == null) s1 = "";
        if (s2 == null) s2 = "";

        int len1 = s1.length();
        int len2 = s2.length();

        // classic Wagner-Fischer 2D dynamic programming table
        int[][] dp = new int[len1 + 1][len2 + 1];

        // base cases: empty string se match karne ki insertion/deletion cost
        for (int i = 0; i <= len1; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= len2; j++) {
            dp[0][j] = j;
        }

        // table fill karte hain comparing characters one by one
        for (int i = 1; i <= len1; i++) {
            char c1 = s1.charAt(i - 1);
            for (int j = 1; j <= len2; j++) {
                char c2 = s2.charAt(j - 1);
                if (c1 == c2) {
                    // same character hai to koi extra cost nahi
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    // substitution, insertion, deletion mein se minimum choose karte hain
                    int costReplace = dp[i - 1][j - 1] + 1;
                    int costDelete = dp[i - 1][j] + 1;
                    int costInsert = dp[i][j - 1] + 1;
                    dp[i][j] = Math.min(costReplace, Math.min(costDelete, costInsert));
                }
            }
        }

        return dp[len1][len2];
    }

    // UC-11: FR-PE-03 compute normalized similarity in range zero to one
    public static double computeNormalizedSimilarity(String response, String acceptedAnswer) {
        // FR-PE-01: pehle dono strings ko normalize karte hain
        String normResp = TextNormalizer.normalize(response);
        String normAns = TextNormalizer.normalize(acceptedAnswer);

        // FR-PE-06: unanswered ya empty response ko zero score milta hai
        if (normResp.isEmpty()) {
            return 0.0;
        }
        if (normAns.isEmpty()) {
            return 0.0;
        }

        // FR-PE-05: agar normalized match exact hai to seedha 1.0 (100%) score
        if (normResp.equals(normAns)) {
            return 1.0;
        }

        // FR-PE-02: edit distance compute karte hain
        int editDist = computeEditDistance(normResp, normAns);
        int maxLen = Math.max(normResp.length(), normAns.length());
        if (maxLen == 0) {
            return 0.0;
        }

        // FR-PE-03: formula: max(0, 1 - editDistance / max(responseLength, acceptedAnswerLength))
        double similarity = 1.0 - ((double) editDist / (double) maxLen);
        return Math.max(0.0, Math.min(1.0, similarity));
    }

    // UC-11: FR-PE-04 evaluate response against all accepted Persian answers and return highest percentage
    public static double evaluate(String response, List<String> acceptedAnswers) {
        // blank response par 0.0 return karte hain
        if (response == null || response.trim().isEmpty() || acceptedAnswers == null || acceptedAnswers.isEmpty()) {
            return 0.0;
        }

        double maxSimilarity = 0.0;
        for (String ans : acceptedAnswers) {
            if (ans != null && !ans.trim().isEmpty()) {
                double sim = computeNormalizedSimilarity(response, ans);
                if (sim > maxSimilarity) {
                    maxSimilarity = sim;
                }
            }
        }

        // FR-PE-04: percentage return karte hain (similarity * 100)
        return Math.max(0.0, Math.min(100.0, maxSimilarity * 100.0));
    }
}
