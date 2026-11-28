package com.persianlearning.business.validation;

import com.persianlearning.business.exception.BlankAlternativeAnswerException;
import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.dto.AlternativePersianTyping;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Unit tests for PersianTypingValidator (UC-09)
public class PersianTypingValidatorTest {

    private List<AlternativePersianTyping> alternatives;

    @BeforeEach
    public void setUp() {
        alternatives = new ArrayList<>();
    }

    @AfterEach
    public void tearDown() {
        alternatives = null;
    }

    @Test
    public void testValidQuestionWithoutAlternativesReturnsOk() {
        ValidationResult result = PersianTypingValidator.validate(
                "Type the Persian word for water:",
                "آب",
                null
        );
        assertTrue(result.isValid());
    }

    @Test
    public void testValidQuestionWithDistinctAlternativesReturnsOk() {
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", "کتاب من", 1));
        alternatives.add(new AlternativePersianTyping("alt-2", "q-1", "کتابم", 2));

        ValidationResult result = PersianTypingValidator.validate(
                "Type 'my book' in Persian:",
                "این کتاب من است",
                alternatives
        );
        assertTrue(result.isValid());
    }

    @Test
    public void testBlankPromptThrowsBlankPromptException() {
        BlankPromptException ex = assertThrows(BlankPromptException.class, () -> {
            PersianTypingValidator.validateOrThrow("", "کتاب", alternatives);
        });
        assertEquals("prompt", ex.getField());
    }

    @Test
    public void testWhitespacePromptThrowsBlankPromptException() {
        BlankPromptException ex = assertThrows(BlankPromptException.class, () -> {
            PersianTypingValidator.validateOrThrow("   \t\n  ", "کتاب", alternatives);
        });
        assertEquals("prompt", ex.getField());
    }

    @Test
    public void testBlankModelAnswerThrowsBlankModelAnswerException() {
        BlankModelAnswerException ex = assertThrows(BlankModelAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Type the word:", "", alternatives);
        });
        assertEquals("modelAnswer", ex.getField());
    }

    @Test
    public void testIgnorableOnlyModelAnswerThrowsBlankModelAnswerException() {
        BlankModelAnswerException ex = assertThrows(BlankModelAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Type the word:", "  ـ  ـ  ", alternatives);
        });
        assertEquals("modelAnswer", ex.getField());
    }

    @Test
    public void testBlankAlternativeThrowsBlankAlternativeAnswerException() {
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", "  ", 1));

        BlankAlternativeAnswerException ex = assertThrows(BlankAlternativeAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Prompt", "کتاب", alternatives);
        });
        assertEquals("alternativeAnswers", ex.getField());
    }

    @Test
    public void testAlternativeIdenticalToModelAnswerThrowsDuplicateAcceptedAnswerException() {
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", "کتاب", 1));

        DuplicateAcceptedAnswerException ex = assertThrows(DuplicateAcceptedAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Prompt", "کتاب", alternatives);
        });
        assertEquals("alternativeAnswers", ex.getField());
    }

    @Test
    public void testAlternativeNormalizedEquivalentToModelAnswerThrowsDuplicate() {
        // Arabic kaf (\u0643) vs Persian kaf (\u06A9)
        // Both normalize to the same Persian form
        String modelAnswer = "\u06A9\u062A\u0627\u0628";
        String arabicKafAlt = "\u0643\u062A\u0627\u0628";
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", arabicKafAlt, 1));

        DuplicateAcceptedAnswerException ex = assertThrows(DuplicateAcceptedAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Prompt", modelAnswer, alternatives);
        });
        assertEquals("alternativeAnswers", ex.getField());
    }

    @Test
    public void testDuplicateAlternativesThrowDuplicateAcceptedAnswerException() {
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", "سلام", 1));
        alternatives.add(new AlternativePersianTyping("alt-2", "q-1", "سلام", 2));

        DuplicateAcceptedAnswerException ex = assertThrows(DuplicateAcceptedAnswerException.class, () -> {
            PersianTypingValidator.validateOrThrow("Prompt", "درود", alternatives);
        });
        assertEquals("alternativeAnswers", ex.getField());
    }

    @Test
    public void testValidateReturnsValidationResultErrorOnInvalid() {
        ValidationResult result = PersianTypingValidator.validate(
                "",
                "کتاب",
                alternatives
        );
        assertFalse(result.isValid());
        assertEquals("prompt", result.getField());
        assertNotNull(result.getMessage());
    }

    @Test
    public void testValidateReturnsValidationResultOkOnValid() {
        alternatives.add(new AlternativePersianTyping("alt-1", "q-1", "درود", 1));
        ValidationResult result = PersianTypingValidator.validate(
                "Type Persian greeting:",
                "سلام",
                alternatives
        );
        assertTrue(result.isValid());
    }
}
