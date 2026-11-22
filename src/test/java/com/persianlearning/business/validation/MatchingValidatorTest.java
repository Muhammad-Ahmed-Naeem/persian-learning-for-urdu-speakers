package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.ConflictingPairException;
import com.persianlearning.business.exception.DuplicatePairException;
import com.persianlearning.business.exception.IncompletePairException;
import com.persianlearning.business.exception.InsufficientPairsException;
import com.persianlearning.model.MatchingPair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MatchingValidatorTest {

    @Test
    public void validPairsDoNotThrow() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "hello", "کتاب", "book");

        // Act
        MatchingValidator.validate("Match the words", pairs);

        // Assert
        assertEquals(2, pairs.size());
    }

    @Test
    public void blankPromptThrowsBlankPromptException() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "hello", "کتاب", "book");

        // Act
        BlankPromptException exception = org.junit.jupiter.api.Assertions.assertThrows(
                BlankPromptException.class,
                () -> MatchingValidator.validate("   ", pairs));

        // Assert
        assertEquals("prompt", exception.getField());
        assertTrue(exception.getMessage().contains("Prompt cannot be blank"));
        assertTrue(exception.getMessage().contains("Enter the question prompt"));
    }

    @Test
    public void fewerThanTwoPairsThrowsInsufficientPairsException() {
        // Arrange
        List<MatchingPair> pairs = new ArrayList<MatchingPair>();
        pairs.add(pair("سلام", "hello"));

        // Act
        InsufficientPairsException exception = org.junit.jupiter.api.Assertions.assertThrows(
                InsufficientPairsException.class,
                () -> MatchingValidator.validate("Match the words", pairs));

        // Assert
        assertEquals("pairs", exception.getField());
        assertTrue(exception.getMessage().contains("at least two pairs"));
    }

    @Test
    public void blankSideThrowsIncompletePairException() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "  ", "کتاب", "book");

        // Act
        IncompletePairException exception = org.junit.jupiter.api.Assertions.assertThrows(
                IncompletePairException.class,
                () -> MatchingValidator.validate("Match the words", pairs));

        // Assert
        assertEquals("pairs", exception.getField());
        assertTrue(exception.getMessage().contains("incomplete"));
        assertTrue(exception.getMessage().contains("left item and a right item"));
    }

    @Test
    public void repeatedPairThrowsDuplicatePairException() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "hello", "سلام", "hello");

        // Act
        DuplicatePairException exception = org.junit.jupiter.api.Assertions.assertThrows(
                DuplicatePairException.class,
                () -> MatchingValidator.validate("Match the words", pairs));

        // Assert
        assertEquals("pairs", exception.getField());
        assertTrue(exception.getMessage().contains("repeated"));
    }

    @Test
    public void sameLeftDifferentRightThrowsConflictingPairException() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "hello", "سلام", "peace");

        // Act
        ConflictingPairException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ConflictingPairException.class,
                () -> MatchingValidator.validate("Match the words", pairs));

        // Assert
        assertEquals("pairs", exception.getField());
        assertTrue(exception.getMessage().contains("unambiguous"));
    }

    @Test
    public void sameRightDifferentLeftThrowsConflictingPairException() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام", "hello", "درود", "hello");

        // Act
        ConflictingPairException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ConflictingPairException.class,
                () -> MatchingValidator.validate("Match the words", pairs));

        // Assert
        assertTrue(exception.getMessage().contains("right item"));
        assertTrue(exception.getMessage().contains("unambiguous"));
    }

    @Test
    public void persianAndUrduTextIsAcceptedUnchanged() {
        // Arrange
        List<MatchingPair> pairs = twoPairs("سلام، حال شما چطور است؟", "آپ کیسے ہیں؟", "کتاب", "کتاب");

        // Act
        MatchingValidator.validate("الفاظ جوڑیں", pairs);

        // Assert
        assertEquals("سلام، حال شما چطور است؟", pairs.get(0).getLeftItem());
        assertEquals("آپ کیسے ہیں؟", pairs.get(0).getRightItem());
    }

    private List<MatchingPair> twoPairs(String leftOne, String rightOne, String leftTwo, String rightTwo) {
        List<MatchingPair> pairs = new ArrayList<MatchingPair>();
        pairs.add(pair(leftOne, rightOne));
        pairs.add(pair(leftTwo, rightTwo));
        return pairs;
    }

    private MatchingPair pair(String left, String right) {
        return new MatchingPair(null, null, left, right, 0);
    }
}
