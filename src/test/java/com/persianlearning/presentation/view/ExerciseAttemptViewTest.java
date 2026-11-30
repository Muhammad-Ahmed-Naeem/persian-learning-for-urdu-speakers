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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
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
    @DisplayName("Urdu counter appears with the first question and follows Next and Previous")
    public void testNavigationNextPrevious() throws Exception {
        for (int i = 1; i <= 5; i++) {
            dalFacade.addQuestion(new Question("q" + i, CH_ID, ExerciseType.TRANSLATION, "ترجمہ کریں", i));
        }
        onEdt(() -> {
            javax.swing.JLabel counter = view.getQuestionIndexLabel();
            assertFalse(counter.isVisible());
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            assertTrue(counter.isVisible());
            javax.swing.JList<Question> list = view.getQuestionList();
            String[] digits = {"۱", "۲", "۳", "۴", "۵"};
            for (int row = 0; row < digits.length; row++) {
                javax.swing.JPanel cell = (javax.swing.JPanel) list.getCellRenderer()
                        .getListCellRendererComponent(list, list.getModel().getElementAt(row), row, row == 0, false);
                javax.swing.JLabel title = (javax.swing.JLabel) cell.getComponent(0);
                assertEquals(digits[row] + "   ترجمہ", title.getText());
            }
            assertEquals("سوال ۱ از ۵", counter.getText());
            view.getNextButton().doClick(0);
            assertEquals("سوال ۲ از ۵", counter.getText());
            view.getPrevButton().doClick(0);
            assertEquals("سوال ۱ از ۵", counter.getText());
            view.setVisible(false);
            return null;
        });
    }

    @ParameterizedTest
    @EnumSource(value = ExerciseType.class, names = {"MULTIPLE_CHOICE", "VOCABULARY_MATCHING"})
    void slowChoiceLoadCanBeRetriedAndPreviousRestoresTheCachedSelection(ExerciseType type) throws Exception {
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.TRANSLATION, type));
        dalFacade.addQuestion(new Question("first", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 1));
        dalFacade.addQuestion(new Question("choices", CH_ID, type, "الفاظ", 2));
        dalFacade.addQuestion(new Question("last", CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 3));
        dalFacade.addOption(new McqOption("book", "choices", "کتاب", true, 0));
        dalFacade.addPair(new MatchingPair("book", "choices", "کتاب", "کتاب", 0));
        CountDownLatch failed = new CountDownLatch(1);
        CountDownLatch loaded = new CountDownLatch(1);
        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            view.getStatusLabel().addPropertyChangeListener("text", event -> {
                if ("سوال لوڈ نہیں ہو سکا۔ دوبارہ کوشش کریں۔".equals(event.getNewValue())) failed.countDown();
                if (view.getCurrentQuestionIndex() == 1 && "".equals(event.getNewValue())) loaded.countDown();
            });
            view.getTranslationTextField().setText("میرا جواب");
            view.getNextButton().doClick(0);
            return null;
        });
        assertTrue(dalFacade.choiceReadStarted.await(5, TimeUnit.SECONDS));
        try {
            onEdt(() -> {
                assertEquals("سوال لوڈ ہو رہا ہے…", view.getStatusLabel().getText());
                assertEquals(0, view.getCurrentQuestionIndex());
                assertFalse(view.getNextButton().isEnabled());
                return null;
            });
        } finally {
            dalFacade.releaseChoiceRead.countDown();
        }
        assertTrue(failed.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals(0, view.getQuestionList().getSelectedIndex());
            assertEquals("میرا جواب", view.getTranslationTextField().getText());
            assertEquals("میرا جواب", businessFacade.getLearnerResponse("first").getTypedAnswer());
            view.getNextButton().doClick(0);
            return null;
        });
        assertTrue(loaded.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            if (type == ExerciseType.MULTIPLE_CHOICE) view.getMcqOption(0).doClick(0);
            else view.getMatchingCombo(0).setSelectedItem("کتاب");
            view.navigateNext();
            view.navigatePrevious();
            assertEquals(1, view.getCurrentQuestionIndex());
            if (type == ExerciseType.MULTIPLE_CHOICE) assertTrue(view.getMcqOption(0).isSelected());
            else assertEquals("کتاب", view.getMatchingCombo(0).getSelectedItem());
            assertEquals(2, dalFacade.choiceReads.get());
            view.setVisible(false);
            return null;
        });
    }

    @Test
    void keyboardReturnsToTheSelectedMcqOptionInBothDirections() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        dalFacade.saveConfiguredTypes(CH_ID, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        dalFacade.addQuestion(new Question("keyboard", CH_ID, ExerciseType.MULTIPLE_CHOICE, "جواب چنیں", 1));
        dalFacade.addOption(new McqOption("first", "keyboard", "آب", true, 0));
        dalFacade.addOption(new McqOption("second", "keyboard", "نان", false, 1));
        java.awt.Robot robot = new java.awt.Robot();
        robot.setAutoDelay(50);
        try {
            onEdt(() -> {
                view.startAttemptForChapter(CH_ID, CH_TITLE);
                java.awt.Window window = javax.swing.SwingUtilities.getWindowAncestor(view.getSubmitButton());
                window.setSize(720, 480);
                window.toFront();
                view.getMcqOption(0).requestFocusInWindow();
                return null;
            });
            awaitFocus(view.getMcqOption(0));
            assertFalse(onEdt(() -> view.getMcqOption(0).isSelected()));
            press(robot, java.awt.event.KeyEvent.VK_SPACE);
            assertTrue(onEdt(() -> view.getMcqOption(0).isSelected()));
            for (int index = 0; index < 2; index++) {
                if (index == 1) press(robot, java.awt.event.KeyEvent.VK_DOWN);
                javax.swing.JRadioButton option = view.getMcqOption(index);
                awaitFocus(option);
                assertTrue(onEdt(option::isSelected));
                press(robot, java.awt.event.KeyEvent.VK_TAB);
                assertFalse(onEdt(() -> view.getMcqOption(0).isFocusOwner() || view.getMcqOption(1).isFocusOwner()));
                reverseTab(robot);
                awaitFocus(option);
                reverseTab(robot);
                press(robot, java.awt.event.KeyEvent.VK_TAB);
                awaitFocus(option);
                assertTrue(onEdt(option::isSelected));
            }
        } finally {
            onEdt(() -> {
                javax.swing.SwingUtilities.getWindowAncestor(view.getSubmitButton()).dispose();
                return null;
            });
        }
    }

    private static void press(java.awt.Robot robot, int key) {
        robot.keyPress(key);
        robot.keyRelease(key);
        robot.waitForIdle();
    }

    private static void reverseTab(java.awt.Robot robot) {
        robot.keyPress(java.awt.event.KeyEvent.VK_SHIFT);
        try {
            press(robot, java.awt.event.KeyEvent.VK_TAB);
        } finally {
            robot.keyRelease(java.awt.event.KeyEvent.VK_SHIFT);
        }
        robot.waitForIdle();
    }

    private static void awaitFocus(java.awt.Component component) throws Exception {
        for (int i = 0; i < 60; i++) {
            if (onEdt(component::isFocusOwner)) return;
            Thread.sleep(50);
        }
        fail("Keyboard focus did not reach the expected option");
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
    void continueIsTheDefaultInTheUrduConfirmationAndKeepsTheCompletedAnswer() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        dalFacade.addQuestion(new Question("q", CH_ID, ExerciseType.TRANSLATION, "ترجمہ کریں", 1));
        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            view.getTranslationTextField().setText("پانی");
            java.util.concurrent.CompletableFuture<Void> checked = new java.util.concurrent.CompletableFuture<>();
            javax.swing.SwingUtilities.invokeLater(() -> {
                for (java.awt.Window window : java.awt.Window.getWindows()) {
                    if (!(window instanceof javax.swing.JDialog) || !window.isShowing()) continue;
                    javax.swing.JDialog dialog = (javax.swing.JDialog) window;
                    if (!"مشق جمع کریں؟".equals(dialog.getTitle())) continue;
                    try {
                        JOptionPane pane = (JOptionPane) dialog.getContentPane().getComponent(0);
                        assertEquals("کیا آپ مشق جمع کرنا چاہتے ہیں؟", pane.getMessage());
                        assertArrayEquals(new String[]{"جمع کریں", "مشق جاری رکھیں"}, pane.getOptions());
                        javax.swing.JButton button = dialog.getRootPane().getDefaultButton();
                        assertEquals("مشق جاری رکھیں", button.getText());
                        button.doClick(0);
                        checked.complete(null);
                    } catch (Throwable failure) {
                        checked.completeExceptionally(failure);
                    } finally {
                        dialog.dispose();
                    }
                    return;
                }
            });
            view.getSubmitButton().doClick(0);
            assertTrue(checked.isDone());
            checked.join();
            assertEquals(0, view.getCurrentQuestionIndex());
            assertEquals("پانی", view.getTranslationTextField().getText());
            assertEquals("پانی", businessFacade.getLearnerResponse("q").getTypedAnswer());
            assertNull(businessFacade.getLatestExerciseResult());
            view.setVisible(false);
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

        CountDownLatch opened = new CountDownLatch(1);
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
            assertEquals("سوال ۲ اور ۴ کے جواب باقی ہیں۔ ان کے لیے صفر نمبر ملیں گے۔"
                    + "\nکیا آپ پھر بھی مشق جمع کرنا چاہتے ہیں؟", submissionView.message);
            assertEquals("پانی", submissionView.getTranslationTextField().getText());
            assertEquals(2, submissionView.getCurrentQuestionIndex());
            assertEquals("پانی", businessFacade.getLearnerResponse("translation-1").getTypedAnswer());
            assertEquals("پانی", businessFacade.getLearnerResponse("translation-3").getTypedAnswer());
            assertNull(businessFacade.getLatestExerciseResult());

            submissionView.setOnSubmissionSuccess(opened::countDown);
            submissionView.choice = JOptionPane.YES_OPTION;
            submissionView.getSubmitButton().doClick(0);

            return null;
        });
        assertTrue(opened.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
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

        CountDownLatch failed = new CountDownLatch(1);
        CountDownLatch opened = new CountDownLatch(1);
        AtomicInteger resultsOpened = new AtomicInteger();
        SubmissionConfirmationView submissionView = onEdt(SubmissionConfirmationView::new);
        onEdt(() -> {
            submissionView.getStatusLabel().addPropertyChangeListener("text", event -> {
                if ("مشق کا نتیجہ تیار نہیں ہو سکا۔ دوبارہ کوشش کریں۔".equals(event.getNewValue())) failed.countDown();
            });
            submissionView.choice = JOptionPane.YES_OPTION;
            submissionView.setBusinessFacade(businessFacade);
            submissionView.setOnSubmissionSuccess(() -> {
                assertTrue(javax.swing.SwingUtilities.isEventDispatchThread());
                resultsOpened.incrementAndGet();
                opened.countDown();
            });
            submissionView.startAttemptForChapter(CH_ID, CH_TITLE);
            submissionView.getCompletionTextField().setText("آب");
            businessFacade.recordLearnerResponse("second", savedAnswer);
            dalFacade.failingRead = type;

            submissionView.getSubmitButton().doClick(0);

            return null;
        });
        assertTrue(dalFacade.scoringStarted.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals("آپ کے جوابات جانچے جا رہے ہیں…", submissionView.getStatusLabel().getText());
            assertFalse(submissionView.getSubmitButton().isEnabled());
            assertFalse(submissionView.getCompletionTextField().isEditable());
            submissionView.getSubmitButton().doClick(0);
            submissionView.promptSubmitConfirmation();
            assertEquals(1, submissionView.confirmations);
            return null;
        });
        dalFacade.releaseScoring.countDown();
        assertTrue(failed.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertTrue(submissionView.getSubmitButton().isEnabled());
            assertTrue(submissionView.getCompletionTextField().isEditable());
            assertEquals("آب", submissionView.getCompletionTextField().getText());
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

            return null;
        });
        assertTrue(opened.await(5, TimeUnit.SECONDS));
        onEdt(() -> {
            assertEquals(1, resultsOpened.get());
            assertEquals(100.0, businessFacade.getLatestExerciseResult().getOverallScore(), 0.001);
            assertNull(businessFacade.getActiveExerciseAttempt());
            return null;
        });
    }

    @Test
    void backProtectsCurrentAndEarlierAnswersUntilDiscarded() throws Exception {
        verifyExitGuard(false);
    }

    @Test
    void windowCloseProtectsCurrentAndEarlierAnswersUntilDiscarded() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        verifyExitGuard(true);
    }

    private void verifyExitGuard(boolean closeWindow) throws Exception {
        dalFacade.addQuestion(new Question("first", CH_ID, ExerciseType.TRANSLATION, "اول", 1));
        dalFacade.addQuestion(new Question("second", CH_ID, ExerciseType.TRANSLATION, "دوم", 2));
        onEdt(() -> {
            ExitConfirmationView editor = new ExitConfirmationView();
            editor.setBusinessFacade(businessFacade);
            AtomicInteger exits = new AtomicInteger();
            editor.setOnBackToChapter(exits::incrementAndGet);
            editor.startAttemptForChapter(CH_ID, CH_TITLE);
            java.awt.Window window = javax.swing.SwingUtilities.getWindowAncestor(editor.getBackButton());
            Runnable leave = () -> {
                if (closeWindow) {
                    window.dispatchEvent(new java.awt.event.WindowEvent(window, java.awt.event.WindowEvent.WINDOW_CLOSING));
                } else {
                    editor.getBackButton().doClick(0);
                }
            };
            try {
                editor.getNextButton().doClick(0);
                leave.run();
                assertEquals(0, editor.prompts);
                assertEquals(1, exits.get());

                editor.startAttemptForChapter(CH_ID, CH_TITLE);
                editor.getTranslationTextField().setText("پہلا جواب");
                leave.run();
                assertEquals(1, editor.prompts);
                assertEquals(0, editor.getCurrentQuestionIndex());
                assertEquals("پہلا جواب", editor.getTranslationTextField().getText());

                editor.getNextButton().doClick(0);
                leave.run(); // Only the previous question has an answer.
                editor.getTranslationTextField().setText("دوسرا جواب");
                leave.run();
                assertEquals(3, editor.prompts);
                assertEquals(1, exits.get());
                assertEquals(1, editor.getCurrentQuestionIndex());
                assertEquals("دوسرا جواب", editor.getTranslationTextField().getText());
                assertEquals("پہلا جواب", businessFacade.getLearnerResponse("first").getTypedAnswer());
                if (window != null) assertTrue(window.isVisible());

                editor.discard = true;
                leave.run();
                assertEquals(4, editor.prompts);
                assertEquals(2, exits.get());
                if (window != null) assertFalse(window.isVisible());
                editor.startAttemptForChapter(CH_ID, CH_TITLE);
                assertEquals("", editor.getTranslationTextField().getText());
            } finally {
                if (window != null) window.dispose();
            }
            return null;
        });
    }

    @Test
    void allChaptersChecksDraftBeforeCallingLibraryNavigation() throws Exception {
        dalFacade.addQuestion(new Question("first", CH_ID, ExerciseType.TRANSLATION, "اول", 1));
        onEdt(() -> {
            ExitConfirmationView editor = new ExitConfirmationView();
            editor.setBusinessFacade(businessFacade);
            AtomicInteger library = new AtomicInteger();
            editor.setOnAllChapters(library::incrementAndGet);
            editor.setOnBackToChapter(() -> fail("Expected the chapter library"));
            editor.startAttemptForChapter(CH_ID, CH_TITLE);
            try {
                editor.getTranslationTextField().setText("میرا جواب");
                editor.getAllChaptersButton().doClick(0);
                assertEquals(1, editor.prompts);
                assertEquals(0, library.get());
                assertEquals(0, editor.getCurrentQuestionIndex());
                assertEquals("میرا جواب", editor.getTranslationTextField().getText());
                editor.discard = true;
                editor.getAllChaptersButton().doClick(0);
                assertEquals(2, editor.prompts);
                assertEquals(1, library.get());
            } finally {
                editor.setVisible(false);
            }
            return null;
        });
    }

    @Test
    void compactWindowWrapsUrduAndKeepsNavigationVisible() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        String prompt = String.join(" ", Collections.nCopies(55, "اس جملے کا ترجمہ کریں۔"));
        dalFacade.addQuestion(new Question("long", CH_ID, ExerciseType.TRANSLATION, prompt, 1));
        dalFacade.addQuestion(new Question("next", CH_ID, ExerciseType.TRANSLATION, "ترجمہ کریں", 2));
        onEdt(() -> {
            view.startAttemptForChapter(CH_ID, CH_TITLE);
            javax.swing.JFrame frame = (javax.swing.JFrame)
                    javax.swing.SwingUtilities.getWindowAncestor(view.getNextButton());
            try {
                frame.setSize(720, 480);
                frame.validate();
                javax.swing.JTextArea question = NavigationTestSupport.named(frame.getContentPane(),
                        "exercise.prompt", javax.swing.JTextArea.class);
                javax.swing.JScrollPane scroll = (javax.swing.JScrollPane)
                        javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane.class, question);
                assertTrue(question.getLineWrap() && question.getWrapStyleWord());
                assertFalse(question.getComponentOrientation().isLeftToRight());
                assertFalse(scroll.getHorizontalScrollBar().isVisible());
                assertTrue(scroll.getVerticalScrollBar().isVisible());
                assertTrue(question.modelToView(question.getDocument().getLength()).y > scroll.getViewport().getHeight());
                for (javax.swing.JComponent control : Arrays.asList(view.getNextButton(), view.getSubmitButton(),
                        view.getTranslationTextField())) {
                    assertTrue(control.getWidth() > 0 && control.getHeight() > 0);
                    assertEquals(new java.awt.Rectangle(0, 0, control.getWidth(), control.getHeight()),
                            control.getVisibleRect());
                }
                view.getNextButton().doClick(0);
                assertEquals(1, view.getCurrentQuestionIndex());
            } finally {
                frame.dispose();
            }
            return null;
        });
    }

    private static class ExitConfirmationView extends ExerciseAttemptView {
        int prompts;
        boolean discard;

        @Override boolean confirmDiscardAnswers() {
            prompts++;
            return discard;
        }
    }

    private static class ScoringStorage extends InMemoryDALFacade {
        private final AtomicInteger choiceReads = new AtomicInteger();
        private final CountDownLatch choiceReadStarted = new CountDownLatch(1);
        private final CountDownLatch releaseChoiceRead = new CountDownLatch(1);

        @Override
        public List<McqOption> getOptionsByQuestionId(String id) {
            checkChoiceLoad(id);
            return super.getOptionsByQuestionId(id);
        }

        @Override
        public List<MatchingPair> getPairsByQuestionId(String id) {
            checkChoiceLoad(id);
            return super.getPairsByQuestionId(id);
        }

        private void checkChoiceLoad(String id) {
            if (!"choices".equals(id)) return;
            assertFalse(javax.swing.SwingUtilities.isEventDispatchThread());
            if (choiceReads.incrementAndGet() == 1) {
                choiceReadStarted.countDown();
                try {
                    assertTrue(releaseChoiceRead.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException interrupted) {
                    throw new AssertionError(interrupted);
                }
                throw new DataAccessException("Simulated choice load failure", null);
            }
        }

        private volatile ExerciseType failingRead;
        private final CountDownLatch scoringStarted = new CountDownLatch(1);
        private final CountDownLatch releaseScoring = new CountDownLatch(1);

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
                assertFalse(javax.swing.SwingUtilities.isEventDispatchThread());
                scoringStarted.countDown();
                try {
                    assertTrue(releaseScoring.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException interrupted) {
                    throw new AssertionError(interrupted);
                }
                throw new DataAccessException("Simulated scoring read failed.", null);
            }
        }
    }

    private static class SubmissionConfirmationView extends ExerciseAttemptView {
        private int choice = JOptionPane.NO_OPTION;
        private String message;
        private int messageType;
        private int confirmations;

        @Override
        int showSubmissionConfirmation(String message, int messageType) {
            confirmations++;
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
