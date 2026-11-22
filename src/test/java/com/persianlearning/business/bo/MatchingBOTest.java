package com.persianlearning.business.bo;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.DeletionNotConfirmedException;
import com.persianlearning.business.exception.InvalidDisplayOrderException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ExerciseType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.model.MatchingPair;
import com.persianlearning.model.VocabularyMatchingQuestion;
import com.persianlearning.stubs.MatchingMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MatchingBOTest {

    private MatchingMemory memory;
    private MatchingBO matchingBO;

    @BeforeEach
    public void setUp() {
        memory = new MatchingMemory();
        matchingBO = new MatchingBO(memory);
        memory.addChapter(new Chapter("chapter-1", "Greetings"));
    }

    @Test
    public void createRetrievesTypeAndPairOrder() {
        // Arrange
        List<MatchingPair> pairs = pairs("کتاب", "book", "سلام", "hello");

        // Act
        ValidationResult result = matchingBO.createQuestion("chapter-1", "Match the words", pairs);

        // Assert
        assertTrue(result.isValid());
        List<QuestionDTO> questions = matchingBO.getQuestions("chapter-1");
        assertEquals(1, questions.size());
        assertEquals(ExerciseType.VOCABULARY_MATCHING, questions.get(0).getExerciseType());
        assertEquals("Match the words", questions.get(0).getPrompt());
        VocabularyMatchingQuestion saved = matchingBO.getQuestion(questions.get(0).getQuestionId());
        assertEquals(ExerciseType.VOCABULARY_MATCHING, saved.getExerciseType());
        List<MatchingPairDTO> stored = matchingBO.getPairs(saved.getQuestionId());
        assertEquals(1, stored.get(0).getOrderIndex());
        assertEquals("کتاب", stored.get(0).getLeftItem());
        assertEquals("book", stored.get(0).getRightItem());
        assertEquals(2, stored.get(1).getOrderIndex());
        assertEquals("سلام", stored.get(1).getLeftItem());
    }

    @Test
    public void missingChapterThrowsChapterNotFoundException() {
        // Arrange
        List<MatchingPair> pairs = pairs("کتاب", "book", "سلام", "hello");

        // Act
        ChapterNotFoundException exception = assertThrows(ChapterNotFoundException.class,
                () -> matchingBO.createQuestion("missing", "Match the words", pairs));

        // Assert
        assertEquals("chapterId", exception.getField());
        assertTrue(exception.getMessage().contains("Chapter was not found"));
        assertEquals(0, matchingBO.getQuestions("chapter-1").size());
    }

    @Test
    public void editKeepsLastValidQuestionWhenPromptIsBlank() {
        // Arrange
        ValidationResult created = matchingBO.createQuestion("chapter-1", "Match the words", pairs("کتاب", "book", "سلام", "hello"));
        assertTrue(created.isValid());
        String id = matchingBO.getQuestions("chapter-1").get(0).getQuestionId();

        // Act
        assertThrows(com.persianlearning.business.exception.BlankPromptException.class,
                () -> matchingBO.updateQuestion(id, " ", pairs("در", "door", "آب", "water")));

        // Assert
        VocabularyMatchingQuestion saved = matchingBO.getQuestion(id);
        assertEquals("Match the words", saved.getPrompt());
        assertEquals("کتاب", matchingBO.getPairs(id).get(0).getLeftItem());
    }

    @Test
    public void failedPairWriteDoesNotReplaceSavedPairs() {
        // Arrange
        matchingBO.createQuestion("chapter-1", "Match the words", pairs("کتاب", "book", "سلام", "hello"));
        String id = matchingBO.getQuestions("chapter-1").get(0).getQuestionId();
        memory.failNextPair();

        // Act
        assertThrows(com.persianlearning.dal.exception.DataAccessException.class,
                () -> matchingBO.updateQuestion(id, "Match again", pairs("در", "door", "آب", "water")));

        // Assert
        assertEquals("Match the words", matchingBO.getQuestion(id).getPrompt());
        assertEquals("کتاب", matchingBO.getPairs(id).get(0).getLeftItem());
        assertEquals("سلام", matchingBO.getPairs(id).get(1).getLeftItem());
    }

    @Test
    public void deleteWarningNamesPairsAndCancelledDeleteLeavesThem() {
        // Arrange
        matchingBO.createQuestion("chapter-1", "Match the words", pairs("کتاب", "book", "سلام", "hello"));
        String id = matchingBO.getQuestions("chapter-1").get(0).getQuestionId();

        // Act
        String warning = matchingBO.getDeleteWarning(id);
        DeletionNotConfirmedException exception = assertThrows(DeletionNotConfirmedException.class,
                () -> matchingBO.deleteQuestion(id, false));

        // Assert
        assertTrue(warning.contains("کتاب"));
        assertTrue(warning.contains("سلام"));
        assertTrue(warning.contains("also remove"));
        assertTrue(exception.getMessage().contains("not confirmed"));
        assertEquals(2, matchingBO.getPairs(id).size());
    }

    @Test
    public void confirmedDeleteRemovesQuestionAndPairs() {
        // Arrange
        matchingBO.createQuestion("chapter-1", "Match the words", pairs("کتاب", "book", "سلام", "hello"));
        String id = matchingBO.getQuestions("chapter-1").get(0).getQuestionId();

        // Act
        ValidationResult result = matchingBO.deleteQuestion(id, true);

        // Assert
        assertTrue(result.isValid());
        assertEquals(0, matchingBO.getQuestions("chapter-1").size());
        assertEquals(0, memory.getPairsByQuestionId(id).size());
        assertNull(memory.getQuestionById(id));
    }

    @Test
    public void missingQuestionThrowsQuestionNotFoundException() {
        // Arrange
        String missingId = "missing-question";

        // Act
        QuestionNotFoundException exception = assertThrows(QuestionNotFoundException.class,
                () -> matchingBO.getQuestion(missingId));

        // Assert
        assertEquals("questionId", exception.getField());
        assertTrue(exception.getMessage().contains("Question was not found"));
    }

    @Test
    public void reorderSwapsDisplayOrderAndRejectsASingleQuestion() {
        // Arrange
        MatchingMemory one = new MatchingMemory();
        one.addChapter(new Chapter("chapter-1", "Greetings"));
        MatchingBO aloneBo = new MatchingBO(one);
        aloneBo.createQuestion("chapter-1", "Only", pairs("کتاب", "book", "سلام", "hello"));
        String onlyId = aloneBo.getQuestions("chapter-1").get(0).getQuestionId();
        matchingBO.createQuestion("chapter-1", "First", pairs("کتاب", "book", "سلام", "hello"));
        matchingBO.createQuestion("chapter-1", "Second", pairs("در", "door", "آب", "water"));
        String first = matchingBO.getQuestions("chapter-1").get(0).getQuestionId();
        String second = matchingBO.getQuestions("chapter-1").get(1).getQuestionId();

        // Act
        InvalidDisplayOrderException alone = assertThrows(InvalidDisplayOrderException.class,
                () -> aloneBo.reorderQuestion("chapter-1", onlyId, true));
        ValidationResult moved = matchingBO.reorderQuestion("chapter-1", second, true);

        // Assert
        assertTrue(alone.getMessage().contains("at least two"));
        assertTrue(moved.isValid());
        assertEquals(second, matchingBO.getQuestions("chapter-1").get(0).getQuestionId());
        assertEquals(first, matchingBO.getQuestions("chapter-1").get(1).getQuestionId());
    }

    @Test
    public void glossaryTermCanFillAPairWithoutChangingTheGlossary() {
        // Arrange
        memory.addEntry(new GlossaryEntry("entry-1", "chapter-1", "سلام", "السلام"));
        memory.addEntry(new GlossaryEntry("entry-2", "chapter-1", "کتاب", "کتاب"));
        MatchingPair first = matchingBO.pairFromGlossary("chapter-1", "entry-1");
        MatchingPair second = matchingBO.pairFromGlossary("chapter-1", "entry-2");
        List<MatchingPair> pairs = new ArrayList<MatchingPair>();
        pairs.add(first);
        pairs.add(second);

        // Act
        ValidationResult result = matchingBO.createQuestion("chapter-1", "From the glossary", pairs);

        // Assert
        assertTrue(result.isValid());
        assertEquals(2, memory.glossaryCount());
        assertEquals("سلام", memory.getEntryById("entry-1").getPersianWord());
        assertEquals("السلام", memory.getEntryById("entry-1").getUrduMeaning());
        assertEquals("سلام", matchingBO.getQuestions("chapter-1").get(0).getPairs().get(0).getLeftItem());
        assertEquals("السلام", matchingBO.getQuestions("chapter-1").get(0).getPairs().get(0).getRightItem());
    }

    @Test
    public void persianAndUrduRoundTripKeepsEveryCharacter() {
        // Arrange
        List<MatchingPair> pairs = pairs("سلام، حال شما چطور است؟", "آپ کیسے ہیں؟", "کتاب", "کتاب");

        // Act
        matchingBO.createQuestion("chapter-1", "الفاظ جوڑیں", pairs);

        // Assert
        QuestionDTO question = matchingBO.getQuestions("chapter-1").get(0);
        assertEquals("الفاظ جوڑیں", question.getPrompt());
        assertEquals("سلام، حال شما چطور است؟", question.getPairs().get(0).getLeftItem());
        assertEquals("آپ کیسے ہیں؟", question.getPairs().get(0).getRightItem());
    }

    private List<MatchingPair> pairs(String leftOne, String rightOne, String leftTwo, String rightTwo) {
        List<MatchingPair> pairs = new ArrayList<MatchingPair>();
        pairs.add(new MatchingPair(null, null, leftOne, rightOne, 0));
        pairs.add(new MatchingPair(null, null, leftTwo, rightTwo, 0));
        return pairs;
    }
}
