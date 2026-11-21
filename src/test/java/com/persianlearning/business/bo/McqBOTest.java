package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.McqOption;
import com.persianlearning.model.MultipleChoiceQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests for McqBO (UC-05)
// Written by Ahmed Naeem
public class McqBOTest {

    private InMemoryDALFacade dalFacade;
    private McqBO mcqBO;
    private static final String CHAPTER_ID = "test-chapter-1";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        mcqBO = new McqBO(dalFacade);

        // create a valid test chapter first
        Chapter chapter = new Chapter(CHAPTER_ID, "Persian Basics");
        dalFacade.addChapter(chapter);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        mcqBO = null;
    }

    private List<McqOption> createSampleOptions() {
        List<McqOption> list = new ArrayList<>();
        list.add(new McqOption(null, null, "Tehran", true, 1));
        list.add(new McqOption(null, null, "Shiraz", false, 2));
        list.add(new McqOption(null, null, "Isfahan", false, 3));
        return list;
    }

    @Test
    public void testCreateQuestionSuccess() {
        List<McqOption> options = createSampleOptions();
        ValidationResult result = mcqBO.createQuestion(CHAPTER_ID, "What is the capital of Iran?", options);

        assertTrue(result.isValid());

        List<QuestionDTO> questions = mcqBO.getQuestions(CHAPTER_ID);
        assertEquals(1, questions.size());

        QuestionDTO q = questions.get(0);
        assertEquals("What is the capital of Iran?", q.getPrompt());
        assertEquals(1, q.getDisplayOrder());
        assertNotNull(q.getOptions());
        assertEquals(3, q.getOptions().size());
    }

    @Test
    public void testCreateQuestionNonExistentChapterFails() {
        List<McqOption> options = createSampleOptions();
        ValidationResult result = mcqBO.createQuestion("non-existent-ch", "Valid prompt?", options);

        assertFalse(result.isValid());
        assertEquals("chapterId", result.getField());
    }

    @Test
    public void testCreateQuestionValidationErrorFails() {
        // options with 0 correct answers
        List<McqOption> badOptions = new ArrayList<>();
        badOptions.add(new McqOption(null, null, "Opt 1", false, 1));
        badOptions.add(new McqOption(null, null, "Opt 2", false, 2));

        ValidationResult result = mcqBO.createQuestion(CHAPTER_ID, "Some prompt?", badOptions);
        assertFalse(result.isValid());
        assertEquals("correctOption", result.getField());

        // verify no partial question was saved in DAL
        List<QuestionDTO> questions = mcqBO.getQuestions(CHAPTER_ID);
        assertEquals(0, questions.size());
    }

    @Test
    public void testSequentialDisplayOrder() {
        mcqBO.createQuestion(CHAPTER_ID, "Question 1?", createSampleOptions());
        mcqBO.createQuestion(CHAPTER_ID, "Question 2?", createSampleOptions());

        List<QuestionDTO> questions = mcqBO.getQuestions(CHAPTER_ID);
        assertEquals(2, questions.size());
        assertEquals(1, questions.get(0).getDisplayOrder());
        assertEquals(2, questions.get(1).getDisplayOrder());
    }

    @Test
    public void testGetQuestionReturnsDomainObject() {
        mcqBO.createQuestion(CHAPTER_ID, "Sample MCQ", createSampleOptions());
        List<QuestionDTO> questions = mcqBO.getQuestions(CHAPTER_ID);
        String qId = questions.get(0).getQuestionId();

        MultipleChoiceQuestion mcq = mcqBO.getQuestion(qId);
        assertNotNull(mcq);
        assertEquals("Sample MCQ", mcq.getPrompt());
        assertEquals(3, mcq.getOptions().size());
        assertNotNull(mcq.getCorrectOption());
        assertEquals("Tehran", mcq.getCorrectOption().getOptionText());
    }

    @Test
    public void testGetOptionsReturnsDTOs() {
        mcqBO.createQuestion(CHAPTER_ID, "Sample MCQ", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        List<McqOptionDTO> options = mcqBO.getOptions(qId);
        assertEquals(3, options.size());
        assertEquals("Tehran", options.get(0).getOptionText());
        assertTrue(options.get(0).isCorrect());
    }

    @Test
    public void testUpdateQuestionSuccess() {
        mcqBO.createQuestion(CHAPTER_ID, "Original prompt", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        List<McqOption> newOptions = new ArrayList<>();
        newOptions.add(new McqOption(null, null, "Tabriz", false, 1));
        newOptions.add(new McqOption(null, null, "Kerman", true, 2));

        ValidationResult result = mcqBO.updateQuestion(qId, "Updated prompt", newOptions);
        assertTrue(result.isValid());

        MultipleChoiceQuestion updated = mcqBO.getQuestion(qId);
        assertEquals("Updated prompt", updated.getPrompt());
        assertEquals(2, updated.getOptions().size());
        assertEquals("Kerman", updated.getCorrectOption().getOptionText());
    }

    @Test
    public void testUpdateNonExistentQuestionFails() {
        ValidationResult result = mcqBO.updateQuestion("fake-q-id", "Some prompt", createSampleOptions());
        assertFalse(result.isValid());
        assertEquals("questionId", result.getField());
    }

    @Test
    public void testGetDeleteWarningContainsOptionCount() {
        mcqBO.createQuestion(CHAPTER_ID, "Delete me?", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        String warning = mcqBO.getDeleteWarning(qId);
        assertNotNull(warning);
        assertTrue(warning.contains("3 answer options"));
    }

    @Test
    public void testDeleteQuestionUnconfirmedDoesNotDelete() {
        mcqBO.createQuestion(CHAPTER_ID, "Keep me", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        ValidationResult result = mcqBO.deleteQuestion(qId, false);
        assertFalse(result.isValid());
        assertEquals("delete", result.getField());

        // verify question still exists
        assertNotNull(mcqBO.getQuestion(qId));
    }

    @Test
    public void testDeleteQuestionConfirmedDeletesCascade() {
        mcqBO.createQuestion(CHAPTER_ID, "Delete me completely", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        ValidationResult result = mcqBO.deleteQuestion(qId, true);
        assertTrue(result.isValid());

        // verify question is gone
        assertNull(mcqBO.getQuestion(qId));
        assertEquals(0, mcqBO.getQuestions(CHAPTER_ID).size());
        assertEquals(0, mcqBO.getOptions(qId).size());
    }

    @Test
    public void testReorderQuestionMoveUpAndDown() {
        mcqBO.createQuestion(CHAPTER_ID, "First Question", createSampleOptions());
        mcqBO.createQuestion(CHAPTER_ID, "Second Question", createSampleOptions());

        List<QuestionDTO> questions = mcqBO.getQuestions(CHAPTER_ID);
        String q1Id = questions.get(0).getQuestionId();
        String q2Id = questions.get(1).getQuestionId();

        // move second question up
        ValidationResult moveUpResult = mcqBO.reorderQuestion(CHAPTER_ID, q2Id, true);
        assertTrue(moveUpResult.isValid());

        // verify orders swapped
        QuestionDTO updatedQ1 = mcqBO.getQuestions(CHAPTER_ID).get(0);
        QuestionDTO updatedQ2 = mcqBO.getQuestions(CHAPTER_ID).get(1);

        assertEquals(q2Id, updatedQ1.getQuestionId());
        assertEquals(1, updatedQ1.getDisplayOrder());

        assertEquals(q1Id, updatedQ2.getQuestionId());
        assertEquals(2, updatedQ2.getDisplayOrder());
    }

    @Test
    public void testReorderAtBoundaryReturnsOk() {
        mcqBO.createQuestion(CHAPTER_ID, "Only Question", createSampleOptions());
        String qId = mcqBO.getQuestions(CHAPTER_ID).get(0).getQuestionId();

        // trying to reorder when only 1 question exists
        ValidationResult result = mcqBO.reorderQuestion(CHAPTER_ID, qId, true);
        assertFalse(result.isValid());
        assertEquals("reorder", result.getField());
    }

    @Test
    public void testNullChapterReturnsEmptyList() {
        List<QuestionDTO> result = mcqBO.getQuestions(null);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
