package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.ConflictingPairException;
import com.persianlearning.business.exception.DuplicatePairException;
import com.persianlearning.business.exception.IncompletePairException;
import com.persianlearning.business.exception.InsufficientPairsException;
import com.persianlearning.model.MatchingPair;

import java.util.ArrayList;
import java.util.List;

public class MatchingValidator {

    public static void validate(String prompt, List<MatchingPair> pairs) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new BlankPromptException("prompt",
                    "Prompt cannot be blank. Enter the question prompt and try again.");
        }
        if (pairs == null || pairs.size() < 2) {
            throw new InsufficientPairsException("pairs",
                    "A vocabulary-matching question needs at least two pairs. Add another complete pair and try again.");
        }
        List<String> leftItems = new ArrayList<String>();
        List<String> rightItems = new ArrayList<String>();
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPair pair = pairs.get(i);
            if (pair == null) {
                throw new IncompletePairException("pairs",
                        "Pair " + (i + 1) + " is incomplete. Enter both a left item and a right item.");
            }
            String left = pair.getLeftItem() == null ? "" : pair.getLeftItem().trim();
            String right = pair.getRightItem() == null ? "" : pair.getRightItem().trim();
            if (left.isEmpty() || right.isEmpty()) {
                throw new IncompletePairException("pairs",
                        "Pair " + (i + 1) + " is incomplete. Enter both a left item and a right item.");
            }
            for (int earlier = 0; earlier < leftItems.size(); earlier++) {
                boolean sameLeft = leftItems.get(earlier).equals(left);
                boolean sameRight = rightItems.get(earlier).equals(right);
                if (sameLeft && sameRight) {
                    throw new DuplicatePairException("pairs",
                            "The pair \"" + left + "\" = \"" + right + "\" is repeated. Remove the duplicate pair and try again.");
                }
                if (sameLeft) {
                    throw new ConflictingPairException("pairs",
                            "The left item \"" + left + "\" is paired with more than one right item. Keep one pair so the match is unambiguous.");
                }
                if (sameRight) {
                    throw new ConflictingPairException("pairs",
                            "The right item \"" + right + "\" is paired with more than one left item. Keep one pair so the match is unambiguous.");
                }
            }
            leftItems.add(left);
            rightItems.add(right);
        }
    }
}
