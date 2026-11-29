package com.persianlearning.business.evaluation;

import com.persianlearning.business.validation.TextNormalizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// UC-11: Translation Evaluation Helper
// Calculates smoothed sentence-level BLEU according to SRS Section 5.7
public class BleuCalculator {

    private BleuCalculator() {
        // utility class hai, iska instance create nahi karna
    }

    // UC-11: FR-TE-01 tokenize normalized text by whitespace
    public static List<String> tokenize(String text) {
        // pehle text ko normalize karte hain (SRS 6.1), phir words mein split karte hain
        if (text == null) {
            return Collections.emptyList();
        }
        String normalized = TextNormalizer.normalize(text);
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        String[] parts = normalized.split("\\s+");
        List<String> tokens = new ArrayList<>();
        for (String p : parts) {
            if (!p.isEmpty()) {
                tokens.add(p);
            }
        }
        return tokens;
    }

    // helper to extract n-grams from list of tokens
    // tokens se n consecutive words ka combination (n-gram) banata hai
    private static Map<String, Integer> getNgramCounts(List<String> tokens, int n) {
        Map<String, Integer> counts = new HashMap<>();
        if (tokens.size() < n) {
            return counts;
        }
        for (int i = 0; i <= tokens.size() - n; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < n; j++) {
                if (j > 0) sb.append(" ");
                sb.append(tokens.get(i + j));
            }
            String ngram = sb.toString();
            counts.put(ngram, counts.getOrDefault(ngram, 0) + 1);
        }
        return counts;
    }

    // UC-11: FR-TE-02 to FR-TE-06 calculate smoothed sentence BLEU against single reference
    public static double calculateSentenceBleu(String candidate, String reference) {
        // FR-TE-08: empty ya blank candidate ko 0 score milega (division by zero avoid karte hain)
        List<String> candTokens = tokenize(candidate);
        if (candTokens.isEmpty()) {
            return 0.0;
        }

        List<String> refTokens = tokenize(reference);
        if (refTokens.isEmpty()) {
            return 0.0;
        }

        int candLen = candTokens.size();
        int refLen = refTokens.size();

        // FR-TE-03: n-gram orders 1 se lekar min(4, candLen) tak use karenge
        int maxN = Math.min(4, candLen);
        if (maxN <= 0) {
            return 0.0;
        }

        // FR-TE-05: brevity penalty calculate karte hain
        // agar candidate reference se lamba hai to BP = 1, warna exp(1 - refLen / candLen)
        double brevityPenalty;
        if (candLen > refLen) {
            brevityPenalty = 1.0;
        } else {
            brevityPenalty = Math.exp(1.0 - ((double) refLen / (double) candLen));
        }

        // FR-TE-04: modified n-gram precision calculate karte hain with add-one smoothing
        // formula: (clippedMatchCount + 1) / (candidateNgramCount + 1)
        double logPrecisionSum = 0.0;
        for (int n = 1; n <= maxN; n++) {
            Map<String, Integer> candNgrams = getNgramCounts(candTokens, n);
            Map<String, Integer> refNgrams = getNgramCounts(refTokens, n);

            int clippedMatches = 0;
            int totalCandNgrams = Math.max(0, candLen - n + 1);

            for (Map.Entry<String, Integer> entry : candNgrams.entrySet()) {
                String ngram = entry.getKey();
                int candCount = entry.getValue();
                int refCount = refNgrams.getOrDefault(ngram, 0);
                clippedMatches += Math.min(candCount, refCount);
            }

            double smoothedPrecision = (double) (clippedMatches + 1) / (double) (totalCandNgrams + 1);
            logPrecisionSum += Math.log(smoothedPrecision);
        }

        // FR-TE-06: BLEU = BP * exp((1 / N) * sum(log(smoothedPrecision)))
        double geometricMean = Math.exp((1.0 / (double) maxN) * logPrecisionSum);
        double bleu = brevityPenalty * geometricMean;

        // score hamesha 0.0 se 1.0 ke darmiyan clamp hona chahiye
        return Math.max(0.0, Math.min(1.0, bleu));
    }

    // UC-11: FR-TE-07 evaluate candidate against all accepted translations and return highest percentage
    public static double evaluate(String candidate, List<String> acceptedTranslations) {
        // unanswered ya blank response par directly 0.0 percentage return hogi
        if (candidate == null || candidate.trim().isEmpty() || acceptedTranslations == null || acceptedTranslations.isEmpty()) {
            return 0.0;
        }

        double maxBleu = 0.0;
        for (String ref : acceptedTranslations) {
            if (ref != null && !ref.trim().isEmpty()) {
                double score = calculateSentenceBleu(candidate, ref);
                if (score > maxBleu) {
                    maxBleu = score;
                }
            }
        }

        // FR-TE-07: question score percentage hota hai (highest BLEU * 100)
        return Math.max(0.0, Math.min(100.0, maxBleu * 100.0));
    }
}
