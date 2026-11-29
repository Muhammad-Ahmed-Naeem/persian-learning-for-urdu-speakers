package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.*;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.*;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JOptionPane;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit test suite for ExerciseAttemptView (UC-11 - Member 2).
 * Verifies question loading, response preservation, and navigation.
 */
public class ExerciseAttemptViewTest {

    private ScoringStorage dalFacade;
    private BusinessFacade businessFacade;
    private ExerciseAttemptView view;

    private static final String CH_ID = "view-ch-1";
    private static final String CH_TITLE = "فصل اول";

    @BeforeEach
    public void setUp() {
        dalFacade = new ScoringStorage();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.TRANSLATION, ExerciseType.PERSIAN_TYPING,
                ExerciseType.VOCABULARY_MATCHING, ExerciseType.SENTENCE_COMPLETION));

        ChapterBO chapterBO = new ChapterBO(dalFacade);
        ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
        ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
        GlossaryBO glossaryBO = new GlossaryBO(dalFacade);
        ExerciseConfigBO exerciseConfigBO = new ExerciseConfigBO(dalFacade);
        McqBO mcqBO = new McqBO(dalFacade);
        MatchingBO matchingBO = new MatchingBO(dalFacade);
        SentenceCompletionBO sentenceCompletionBO = new SentenceCompletionBO(dalFacade);
        TranslationBO translationBO = new TranslationBO(dalFacade);

        PersianTypingBO persianTypingBO = new PersianTypingBO(dalFacade);
        LearnerChapterBO learnerChapterBO = new LearnerChapterBO(dalFacade);
        EvaluationBO evaluationBO = new EvaluationBO(dalFacade);
        ExerciseAttemptBO exerciseAttemptBO = new ExerciseAttemptBO(dalFacade, evaluationBO);
        ExerciseResultBO exerciseResultBO = new ExerciseResultBO(dalFacade);

        businessFacade = new BusinessFacade(
                chapterBO, structureBO, contentBO, glossaryBO,
                exerciseConfigBO, mcqBO, matchingBO, sentenceCompletionBO, translationBO,
                persianTypingBO, learnerChapterBO, exerciseAttemptBO, exerciseResultBO
        );

        view = new ExerciseAttemptView();
        view.setBusinessFacade(businessFacade);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        businessFacade = null;
        view = null;
    }

    @Test
    @DisplayName("startAttemptForChapter loads questions and initializes first question")
    public void testStartAttemptLoadsQuestions() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمه اول", 1);
        q1.setSourceText("من می‌روم");
        q1.setModelAnswer("میں جاتا ہوں");
        dalFacade.addQuestion(q1);

        view.startAttemptForChapter(CH_ID, CH_TITLE);
        assertNotNull(view.getCurrentQuestions());
        assertEquals(1, view.getCurrentQuestions().size());
        assertEquals(0, view.getCurrentQuestionIndex());
    }

    @Test
    @DisplayName("saveCurrentResponse preserves typed translation answer into facade")
    public void testSaveCurrentResponsePreserved() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمه اول", 1);
        q1.setSourceText("من می‌روم");
        dalFacade.addQuestion(q1);

        view.startAttemptForChapter(CH_ID, CH_TITLE);
        view.getTranslationTextField().setText("میرا جواب");
        view.saveCurrentResponse();

        LearnerResponseDTO resp = businessFacade.getLearnerResponse("q1");
        assertNotNull(resp);
        assertEquals("میرا جواب", resp.getTypedAnswer());
    }

    @Test
    @DisplayName("Navigation Next and Previous moves current question index")
    public void testNavigationNextPrevious() {
        Question q1 = new Question("q1", CH_ID, ExerciseType.TRANSLATION, "ترجمه ۱", 1);
        Question q2 = new Question("q2", CH_ID, ExerciseType.PERSIAN_TYPING, "تایپ ۲", 2);
        dalFacade.addQuestion(q1);
        dalFacade.addQuestion(q2);

        view.startAttemptForChapter(CH_ID, CH_TITLE);
        assertEquals(0, view.getCurrentQuestionIndex());

        view.navigateNext();
        assertEquals(1, view.getCurrentQuestionIndex());

        view.navigatePrevious();
        assertEquals(0, view.getCurrentQuestionIndex());
    }

    @Test
    void jumpingBetweenQuestionsPreservesTheSelectedOptionAndPersianDraft() throws Exception {
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.MULTIPLE_CHOICE,
                ExerciseType.TRANSLATION, ExerciseType.PERSIAN_TYPING));
        dalFacade.addQuestion(new Question("mcq", CH_ID, ExerciseType.MULTIPLE_CHOICE, "درست جواب چنیں", 1));
        dalFacade.addOption(new McqOption("water", "mcq", "آب", true, 0));
        dalFacade.addOption(new McqOption("book", "mcq", "کتاب", false, 1));
        dalFacade.addQuestion(new Question("translation", CH_ID, ExerciseType.TRANSLATION, "ترجمہ کریں", 2));
        dalFacade.addQuestion(new Question("typing", CH_ID, ExerciseType.PERSIAN_TYPING, "فارسی میں لکھیں", 3));
        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            view.getMcqOption(1).doClick(0);
            view.getQuestionList().setSelectedIndex(2);
            assertEquals("book", businessFacade.getLearnerResponse("mcq").getSelectedOptionId());
            view.getTypingTextField().setText("آب");
            view.getQuestionList().setSelectedIndex(0);
            assertTrue(view.getMcqOption(1).isSelected());
            view.getNextButton().doClick(0);
            assertEquals(1, view.getQuestionList().getSelectedIndex());
            view.getNextButton().doClick(0);
            assertEquals("آب", view.getTypingTextField().getText());
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void untouchedMatchingQuestionIsUnansweredAndScoresZero() throws Exception {
        addMatchingQuestion();

        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            view.saveCurrentResponse();
            assertEquals(Collections.singletonList("matching"), businessFacade.getUnansweredQuestions());

            ExerciseResultDTO result = businessFacade.confirmAndSubmitExercise();
            assertEquals(1, result.getUnansweredCount());
            assertEquals(0.0, result.getOverallScore());
            return null;
        });
    }

    @Test
    void matchingChoiceCanBeRestoredAndClearedAfterNavigation() throws Exception {
        addMatchingQuestion();
        dalFacade.addQuestion(new Question("translation", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 2));

        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            view.getMatchingCombo(0).setSelectedItem("پانی");
            view.navigateNext();
            view.navigatePrevious();

            assertEquals("پانی", view.getMatchingCombo(0).getSelectedItem());
            assertEquals("", view.getMatchingCombo(1).getSelectedItem());
            assertEquals(Collections.singletonMap("آب", "پانی"),
                    businessFacade.getLearnerResponse("matching").getMatchingPairs());

            view.getMatchingCombo(0).setSelectedIndex(0);
            view.navigateNext();
            view.navigatePrevious();

            assertEquals("", view.getMatchingCombo(0).getSelectedItem());
            assertEquals("", view.getMatchingCombo(1).getSelectedItem());
            assertTrue(businessFacade.getLearnerResponse("matching").getMatchingPairs().isEmpty());
            assertTrue(businessFacade.getUnansweredQuestions().contains("matching"));
            return null;
        });
    }

    @Test
    void displaysTheSavedIncompleteSentenceAndRestoresTheLearnersAnswer() throws Exception {
        String firstSentence = "من هر روز ___ می‌نوشم.";
        String secondSentence = "او به ___ می‌رود.";
        Question first = new SentenceCompletionQuestion("fill-1", CH_ID, "خالی جگہ بھریں", 1,
                firstSentence, "آب");
        Question second = new SentenceCompletionQuestion("fill-2", CH_ID, "مناسب لفظ لکھیں", 2,
                secondSentence, "مدرسه");
        dalFacade.addQuestion(first);
        dalFacade.addQuestion(second);

        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            assertEquals(firstSentence, view.getIncompleteSentenceArea().getText());
            assertFalse(view.getIncompleteSentenceArea().isEditable());
            assertFalse(view.getIncompleteSentenceArea().getComponentOrientation().isLeftToRight());
            view.getCompletionTextField().setText("چای");

            view.navigateNext();
            assertEquals(secondSentence, view.getIncompleteSentenceArea().getText());
            assertEquals("", view.getCompletionTextField().getText());

            view.navigatePrevious();
            assertEquals(firstSentence, view.getIncompleteSentenceArea().getText());
            assertEquals("چای", view.getCompletionTextField().getText());
            return null;
        });
    }

    @Test
    void submissionWarningShowsQuestionPositionsAndKeepsAnswersUntilConfirmed() throws Exception {
        for (int position = 1; position <= 4; position++) {
            Question question = new Question("translation-" + position, CH_ID, ExerciseType.TRANSLATION,
                    "ترجمہ کریں", position * 10);
            question.setSourceText("آب");
            question.setModelAnswer("پانی");
            dalFacade.addQuestion(question);
        }

        onEdt(() -> {
            SubmissionConfirmationView submissionView = new SubmissionConfirmationView();
            submissionView.setBusinessFacade(businessFacade);
            submissionView.startAttemptForChapter(CH_ID, CH_TITLE);
            submissionView.getTranslationTextField().setText("پانی");
            submissionView.navigateNext();
            submissionView.navigateNext();
            submissionView.getTranslationTextField().setText("پانی");

            submissionView.getSubmitButton().doClick(0);

            assertEquals(JOptionPane.WARNING_MESSAGE, submissionView.messageType);
            assertTrue(submissionView.message.contains("\n2، 4\n"));
            assertEquals(2, submissionView.getCurrentQuestionIndex());
            assertEquals("پانی", businessFacade.getLearnerResponse("translation-1").getTypedAnswer());
            assertEquals("پانی", businessFacade.getLearnerResponse("translation-3").getTypedAnswer());
            assertNull(businessFacade.getLatestExerciseResult());

            submissionView.choice = JOptionPane.YES_OPTION;
            submissionView.getSubmitButton().doClick(0);

            ExerciseResultDTO result = businessFacade.getLatestExerciseResult();
            assertNotNull(result);
            assertEquals(2, result.getUnansweredCount());
            assertEquals(50.0, result.getOverallScore(), 0.001);
            return null;
        });
    }

    @ParameterizedTest
    @EnumSource(value = ExerciseType.class, names = {"MULTIPLE_CHOICE", "TRANSLATION", "PERSIAN_TYPING"})
    void failedAnswerReadKeepsResponsesAndDoesNotOpenResultsUntilRetrySucceeds(ExerciseType type) throws Exception {
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.SENTENCE_COMPLETION, type));
        dalFacade.addQuestion(new SentenceCompletionQuestion("first", CH_ID, "خالی جگہ بھریں", 1,
                "من ___ می‌نوشم.", "آب"));
        Question second = new Question("second", CH_ID, type, "دوسرا سوال", 2);
        second.setModelAnswer("آب");
        dalFacade.addQuestion(second);

        LearnerResponseDTO savedAnswer = new LearnerResponseDTO("second", type);
        if (type == ExerciseType.MULTIPLE_CHOICE) {
            dalFacade.addOption(new McqOption("correct", "second", "آب", true, 0));
            savedAnswer.setSelectedOptionId("correct");
        } else {
            savedAnswer.setTypedAnswer("آب");
        }

        onEdt(() -> {
            AtomicInteger resultsOpened = new AtomicInteger();
            SubmissionConfirmationView submissionView = new SubmissionConfirmationView();
            submissionView.choice = JOptionPane.YES_OPTION;
            submissionView.setBusinessFacade(businessFacade);
            submissionView.setOnSubmissionSuccess(resultsOpened::incrementAndGet);
            submissionView.startAttemptForChapter(CH_ID, CH_TITLE);
            submissionView.getCompletionTextField().setText("آب");
            businessFacade.recordLearnerResponse("second", savedAnswer);
            dalFacade.failingRead = type;

            submissionView.getSubmitButton().doClick(0);

            assertEquals("مشق کا نتیجہ تیار نہیں ہو سکا۔ دوبارہ کوشش کریں۔",
                    submissionView.getStatusLabel().getText());
            assertEquals(0, resultsOpened.get());
            assertNull(businessFacade.getLatestExerciseResult());
            assertNotNull(businessFacade.getActiveExerciseAttempt());
            assertEquals("آب", businessFacade.getLearnerResponse("first").getTypedAnswer());
            assertEquals(savedAnswer.getTypedAnswer(), businessFacade.getLearnerResponse("second").getTypedAnswer());
            assertEquals(savedAnswer.getSelectedOptionId(),
                    businessFacade.getLearnerResponse("second").getSelectedOptionId());

            dalFacade.failingRead = null;
            submissionView.getSubmitButton().doClick(0);

            assertEquals(1, resultsOpened.get());
            assertEquals(100.0, businessFacade.getLatestExerciseResult().getOverallScore(), 0.001);
            assertNull(businessFacade.getActiveExerciseAttempt());
            return null;
        });
    }

    private static class ScoringStorage extends InMemoryDALFacade {
        private ExerciseType failingRead;

        @Override
        public List<McqOption> loadMcqOptions(String questionId) {
            checkRead(ExerciseType.MULTIPLE_CHOICE);
            return super.loadMcqOptions(questionId);
        }

        @Override
        public List<AlternativeTranslation> loadTranslationAlternatives(String questionId) {
            checkRead(ExerciseType.TRANSLATION);
            return super.loadTranslationAlternatives(questionId);
        }

        @Override
        public List<AlternativePersianTyping> loadPersianTypingAlternatives(String questionId) {
            checkRead(ExerciseType.PERSIAN_TYPING);
            return super.loadPersianTypingAlternatives(questionId);
        }

        private void checkRead(ExerciseType type) {
            if (type == failingRead) {
                throw new DataAccessException("Simulated scoring read failed.", null);
            }
        }
    }

    private static class SubmissionConfirmationView extends ExerciseAttemptView {
        private int choice = JOptionPane.NO_OPTION;
        private String message;
        private int messageType;

        @Override
        int showSubmissionConfirmation(String message, int messageType) {
            this.message = message;
            this.messageType = messageType;
            return choice;
        }
    }

    private void addMatchingQuestion() {
        dalFacade.addQuestion(new Question("matching", CH_ID, ExerciseType.VOCABULARY_MATCHING, "جوڑے ملائیں", 1));
        dalFacade.addPair(new MatchingPair("first", "matching", "آب", "پانی", 0));
        dalFacade.addPair(new MatchingPair("second", "matching", "نان", "روٹی", 1));
    }
}
