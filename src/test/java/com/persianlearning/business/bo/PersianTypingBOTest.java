package com.persianlearning.business.bo;

import com.persianlearning.business.exception.BlankAlternativeAnswerException;
import com.persianlearning.business.exception.BlankModelAnswerException;
import com.persianlearning.business.exception.BlankPromptException;
import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.DuplicateAcceptedAnswerException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.PersianTypingQuestion;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Unit tests for PersianTypingBO (UC-09)
// Uses InMemoryDALFacade stub for clean isolation
public class PersianTypingBOTest {

    private InMemoryDALFacade dalFacade;
    private PersianTypingBO persianTypingBO;

    private static final String CH_ID = "chapter-pt-1";
    private static final String CH_TITLE = "درس اول: آموزش تایپ فارسی";

    private boolean observerNotified;

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        persianTypingBO = new PersianTypingBO(dalFacade);
        observerNotified = false;
        persianTypingBO.addObserver(new Observer() {
            @Override
            public void update(Observable subject) {
                observerNotified = true;
            }
        });
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        persianTypingBO = null;
    }

    @Test
    public void testCreateQuestionSuccess() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "آب خوردن", 0));

        ValidationResult res = persianTypingBO.createQuestion(
                CH_ID,
                "Type the Persian phrase for drinking water:",
                "آب نوشیدن",
                alts
        );

        assertTrue(res.isValid());
        assertTrue(observerNotified);

        List<QuestionDTO> questions = persianTypingBO.getQuestions(CH_ID);
        assertEquals(1, questions.size());
        QuestionDTO q = questions.get(0);
        assertEquals(ExerciseType.PERSIAN_TYPING, q.getExerciseType());
        assertEquals("Type the Persian phrase for drinking water:", q.getPrompt());
        assertEquals("آب نوشیدن", q.getModelAnswer());
        assertEquals(1, q.getDisplayOrder());

        List<AlternativeAnswerDTO> retrievedAlts = q.getAlternativePersianTypings();
        assertEquals(1, retrievedAlts.size());
        assertEquals("آب خوردن", retrievedAlts.get(0).getAlternativeText());
    }

    @Test
    public void testCreateQuestionNonExistentChapterThrows() {
        assertThrows(ChapterNotFoundException.class, () -> {
            persianTypingBO.createQuestion(
                    "non-existent-ch",
                    "Prompt",
                    "پاسخ",
                    null
            );
        });
    }

    @Test
    public void testCreateQuestionBlankPromptThrows() {
        assertThrows(BlankPromptException.class, () -> {
            persianTypingBO.createQuestion(
                    CH_ID,
                    "   ",
                    "پاسخ",
                    null
            );
        });
    }

    @Test
    public void testCreateQuestionBlankModelAnswerThrows() {
        assertThrows(BlankModelAnswerException.class, () -> {
            persianTypingBO.createQuestion(
                    CH_ID,
                    "Prompt",
                    "   ",
                    null
            );
        });
    }

    @Test
    public void testCreateQuestionDuplicateAlternativeThrows() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "کتاب", 0));

        assertThrows(DuplicateAcceptedAnswerException.class, () -> {
            persianTypingBO.createQuestion(
                    CH_ID,
                    "Prompt",
                    "کتاب",
                    alts
            );
        });
    }

    @Test
    public void testGetQuestionById() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "سلامتی", 0));

        persianTypingBO.createQuestion(
                CH_ID,
                "Prompt 1",
                "سلام",
                alts
        );

        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        String qId = list.get(0).getQuestionId();

        PersianTypingQuestion ptq = persianTypingBO.getQuestion(qId);
        assertNotNull(ptq);
        assertEquals(qId, ptq.getQuestionId());
        assertEquals("Prompt 1", ptq.getPrompt());
        assertEquals("سلام", ptq.getModelAnswer());
        assertEquals(1, ptq.getAlternatives().size());
        assertEquals("سلامتی", ptq.getAlternatives().get(0).getAlternativeText());
    }

    @Test
    public void testUpdateQuestionSuccess() {
        persianTypingBO.createQuestion(CH_ID, "Old Prompt", "قدیم", null);
        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        String qId = list.get(0).getQuestionId();

        observerNotified = false;
        List<AlternativePersianTyping> newAlts = new ArrayList<>();
        newAlts.add(new AlternativePersianTyping(null, null, "جدیدتر", 0));

        ValidationResult res = persianTypingBO.updateQuestion(
                qId,
                "New Prompt",
                "جدید",
                newAlts
        );

        assertTrue(res.isValid());
        assertTrue(observerNotified);

        PersianTypingQuestion updated = persianTypingBO.getQuestion(qId);
        assertEquals("New Prompt", updated.getPrompt());
        assertEquals("جدید", updated.getModelAnswer());
        assertEquals(1, updated.getAlternatives().size());
        assertEquals("جدیدتر", updated.getAlternatives().get(0).getAlternativeText());
    }

    @Test
    public void testUpdateQuestionNonExistentThrows() {
        assertThrows(QuestionNotFoundException.class, () -> {
            persianTypingBO.updateQuestion(
                    "fake-id",
                    "Prompt",
                    "پاسخ",
                    null
            );
        });
    }

    @Test
    public void testDeleteQuestionUnconfirmedThrows() {
        persianTypingBO.createQuestion(CH_ID, "To Delete", "پاسخ", null);
        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        String qId = list.get(0).getQuestionId();

        assertThrows(DeletionNotConfirmedException.class, () -> {
            persianTypingBO.deleteQuestion(qId, false);
        });
    }

    @Test
    public void testDeleteQuestionConfirmedCascadeDeletes() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "پاسخ ۱", 0));
        alts.add(new AlternativePersianTyping(null, null, "پاسخ ۲", 1));

        persianTypingBO.createQuestion(CH_ID, "To Delete", "پاسخ اصلی", alts);
        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        String qId = list.get(0).getQuestionId();

        observerNotified = false;
        ValidationResult res = persianTypingBO.deleteQuestion(qId, true);
        assertTrue(res.isValid());
        assertTrue(observerNotified);

        assertNull(persianTypingBO.getQuestion(qId));
        assertEquals(0, persianTypingBO.getQuestions(CH_ID).size());
        assertEquals(0, dalFacade.getPersianTypingsByQuestionId(qId).size());
    }

    @Test
    public void testGetDeleteWarningContainsAlternativeCount() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "alt-a", 0));
        alts.add(new AlternativePersianTyping(null, null, "alt-b", 1));

        persianTypingBO.createQuestion(CH_ID, "Warning Test", "model", alts);
        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        String qId = list.get(0).getQuestionId();

        String warning = persianTypingBO.getDeleteWarning(qId);
        assertTrue(warning.contains("2 dependent alternative answer(s)"));
    }

    @Test
    public void testMoveQuestionUpAndDown() {
        persianTypingBO.createQuestion(CH_ID, "Question 1", "answer 1", null);
        persianTypingBO.createQuestion(CH_ID, "Question 2", "answer 2", null);

        List<QuestionDTO> list = persianTypingBO.getQuestions(CH_ID);
        assertEquals(2, list.size());
        String q1Id = list.get(0).getQuestionId();
        String q2Id = list.get(1).getQuestionId();

        assertEquals(1, list.get(0).getDisplayOrder());
        assertEquals(2, list.get(1).getDisplayOrder());

        // Moving top question up should return false
        assertFalse(persianTypingBO.moveQuestionUp(CH_ID, q1Id));

        // Moving bottom question up should swap orders
        observerNotified = false;
        assertTrue(persianTypingBO.moveQuestionUp(CH_ID, q2Id));
        assertTrue(observerNotified);

        List<QuestionDTO> reordered = persianTypingBO.getQuestions(CH_ID);
        assertEquals(q2Id, reordered.get(0).getQuestionId());
        assertEquals(1, reordered.get(0).getDisplayOrder());
        assertEquals(q1Id, reordered.get(1).getQuestionId());
        assertEquals(2, reordered.get(1).getDisplayOrder());

        // Moving first question down should swap back
        assertTrue(persianTypingBO.moveQuestionDown(CH_ID, q2Id));
        List<QuestionDTO> swappedBack = persianTypingBO.getQuestions(CH_ID);
        assertEquals(q1Id, swappedBack.get(0).getQuestionId());
        assertEquals(q2Id, swappedBack.get(1).getQuestionId());
    }
}
