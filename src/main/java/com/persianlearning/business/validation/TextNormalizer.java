package com.persianlearning.business.validation;

import java.text.Normalizer;
import java.util.regex.Pattern;

// text normalizer utility according to section 6.1 of iter3 srs
public class TextNormalizer {

    private static final Pattern IGNORABLE_PUNCTUATION =
            Pattern.compile("[\\[\\](){},.\\u060C\\u061B\\u061F!?;:\"'«»\\-]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    // applies unicode nfc, removes diacritics, maps arabic letters to persian, cleans whitespace and punctuation
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }

        // 1. apply selected unicode normalization form nfc
        String result = Normalizer.normalize(text, Normalizer.Form.NFC);

        // 2. remove elongation mark tatweel \u0640
        result = result.replace("\u0640", "");

        // remove optional arabic and persian diacritics and harakat
        // fathatan, dammatan, kasratan, fatha, damma, kasra, shadda, sukun
        result = result.replaceAll("[\u064B-\u065F\u0670\u06D6-\u06ED]", "");

        // 3. convert equivalent arabic characters to persian base forms
        // arabic yeh (\u064A) and alef maksura (\u0649) to persian yeh (\u06CC)
        result = result.replace('\u064A', '\u06CC');
        result = result.replace('\u0649', '\u06CC');

        // arabic kaf (\u0643) to persian kaf / keheh (\u06A9)
        result = result.replace('\u0643', '\u06A9');

        // arabic teh marbuta (\u0629) to persian heh (\u0647)
        result = result.replace('\u0629', '\u0647');

        // Punctuation separates words. Fold Unicode spaces before trimming.
        result = IGNORABLE_PUNCTUATION.matcher(result).replaceAll(" ");
        return WHITESPACE.matcher(result).replaceAll(" ").trim();
    }

    public static boolean areEquivalent(String a, String b) {
        String normA = normalize(a);
        String normB = normalize(b);
        return normA.equalsIgnoreCase(normB);
    }
}
