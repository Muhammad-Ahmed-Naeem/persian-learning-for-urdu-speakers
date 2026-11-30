package com.persianlearning.presentation.view;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import org.junit.jupiter.api.Test;

import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseResultViewTest {

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"0, ۰٪", "25, ۲۵٪", "45.3, ۴۵٫۳٪", "99.96, ۱۰۰٪"})
    void showsTheSameUrduPercentageInSummaryListAndDetails(double score, String expected) throws Exception {
        QuestionResultDTO question = new QuestionResultDTO("q", ExerciseType.TRANSLATION, "ترجمہ کریں", 1,
                "جواب", "نمونہ", score, QuestionStatus.SIMILARITY_BASED, "BLEU");
        ExerciseResultDTO result = new ExerciseResultDTO("chapter", "سبق", score, 1, 1, 0,
                java.util.Collections.singletonList(question));
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            view.displayResult(result);
            assertEquals(expected, view.getOverallScoreLabel().getText());
            assertEquals(expected, view.getResultsTable().getValueAt(0, 2));
            assertEquals("ترجمے کی مماثلت: " + expected, view.getDetailScoreLabel().getText());
            return null;
        });
    }

    @Test
    void compactWindowPaintsOverallMeterBelowPercentageAtZeroQuarterAndFull() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            javax.swing.JFrame frame = (javax.swing.JFrame)
                    javax.swing.SwingUtilities.getWindowAncestor(view.getOverallScoreLabel());
            try {
                frame.setSize(720, 480);
                frame.setVisible(true);
                for (int score : new int[]{0, 25, 100, 0}) {
                    QuestionResultDTO q = new QuestionResultDTO("q", ExerciseType.TRANSLATION, "ترجمہ کریں",
                            1, "جواب", "نمونہ", score, QuestionStatus.SIMILARITY_BASED, "BLEU");
                    view.displayResult(new ExerciseResultDTO("ch", "سبق", (double) score, 1, 1, 0,
                            java.util.Collections.singletonList(q)));
                    frame.validate();
                    javax.swing.JProgressBar meter = view.getScoreMeter();
                    assertEquals(score == 100 ? "۱۰۰٪" : score == 25 ? "۲۵٪" : "۰٪",
                            view.getOverallScoreLabel().getText());
                    assertTrue(meter.isShowing());
                    assertEquals(5, meter.getHeight());
                    assertEquals(meter.getSize(), meter.getVisibleRect().getSize());
                    assertTrue(meter.getLocationOnScreen().y >= view.getOverallScoreLabel().getLocationOnScreen().y
                            + view.getOverallScoreLabel().getHeight());
                    int width = meter.getWidth();
                    java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, 5,
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics2D graphics = image.createGraphics();
                    try { meter.paint(graphics); } finally { graphics.dispose(); }
                    int filled = 0;
                    for (int x = 0; x < width; x++) {
                        if (image.getRGB(x, 2) == meter.getForeground().getRGB()) filled++;
                    }
                    assertEquals(Math.round(width * score / 100f), filled, 1);
                    if (score == 25) assertEquals(meter.getForeground().getRGB(), image.getRGB(width - 1, 2));
                }
            } finally {
                frame.dispose();
            }
            return null;
        });
    }

    @Test
    void selectingAQuestionUpdatesUrduStatusAndItsBackground() throws Exception {
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            List<QuestionResultDTO> questions = new java.util.ArrayList<>(sampleResult().getQuestionResults());
            questions.add(3, new QuestionResultDTO("match", ExerciseType.VOCABULARY_MATCHING,
                    "الفاظ جوڑیں", 4, "آب = پانی", "آب = پانی، نان = روٹی", 50.0,
                    QuestionStatus.PARTIALLY_CORRECT, null));
            questions.get(4).setDisplayOrder(5);
            view.displayResult(new ExerciseResultDTO("chapter-1", "سبق اول", 45.1, 5, 4, 1, questions));
            javax.swing.JLabel label = view.getStatusLabel();
            String[] labels = {"درست", "غلط", "غیر حل شدہ", "جزوی درست", "مشابہت"};
            int[] backgrounds = {0xD5F5E3, 0xFADBD8, 0xEBDCE6, 0xFFE2C2};
            for (int row : new int[]{0, 1, 2, 3, 4, 0}) {
                view.getResultsTable().setRowSelectionInterval(row, row);
                assertEquals(labels[row], label.getText());
                assertEquals(row < backgrounds.length, label.isOpaque());
                if (row < backgrounds.length) {
                    assertEquals(new java.awt.Color(backgrounds[row]), label.getBackground());
                }
            }
            view.getResultsTable().clearSelection();
            assertEquals("", label.getText());
            assertTrue(!label.isOpaque());
            return null;
        });
    }

    @Test
    void showsRoundedOverallScoreAndCorrectiveFeedbackRows() throws Exception {
        // Arrange
        ExerciseResultView view = onEdt(ExerciseResultView::new);
        ExerciseResultDTO result = sampleResult();

        // Act
        onEdt(() -> {
            view.displayResult(result);
            return null;
        });

        // Assert
        assertEquals("۴۳٫۹٪", onEdt(() -> view.getOverallScoreLabel().getText()));
        assertEquals("کل سوالات: ۴ | حل شدہ: ۳ | غیر حل شدہ: ۱", onEdt(() -> view.getSummaryLabel().getText()));
        assertEquals("سبق اول", onEdt(() -> view.getChapterTitle()));
        assertEquals(4, onEdt(() -> view.getResultsModel().getRowCount()));
        assertEquals("آب", onEdt(() -> view.getResultsModel().getValueAt(0, 3)));
        assertEquals("آب", onEdt(() -> view.getResultsModel().getValueAt(0, 4)));
        assertEquals("درست", onEdt(() -> view.getResultsModel().getValueAt(0, 6)));
        assertEquals("غلط", onEdt(() -> view.getResultsModel().getValueAt(1, 6)));
        assertEquals("غیر حل شدہ", onEdt(() -> view.getResultsModel().getValueAt(2, 6)));
        assertEquals("", onEdt(() -> view.getResultsModel().getValueAt(2, 3)));
        assertEquals("الفاظ اور ان کی ترتیب ملنے پر نمبر ملے۔", onEdt(() -> view.getResultsModel().getValueAt(3, 7)));
        assertEquals(43.875, result.getOverallScore());
    }

    @Test
    void missingResultLeavesTheTableEmptyAndExplainsWhatToDo() throws Exception {
        // Arrange
        ExerciseResultBO results = new ExerciseResultBO(null);
        ExerciseResultView view = viewFor(results);

        // Act
        onEdt(() -> {
            view.showLatestResult();
            return null;
        });

        // Assert
        assertEquals(0, onEdt(() -> view.getResultsModel().getRowCount()));
        assertEquals("نتیجہ دیکھنے کے لیے پہلے مشق جمع کریں۔", onEdt(() -> view.getSummaryLabel().getText()));
        assertNull(results.getLatestResult());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void unreadableSubmittedResultShowsRetryMessage(boolean invalidScore) throws Exception {
        ExerciseResultDTO submitted = sampleResult();
        ExerciseResultBO results = new ExerciseResultBO(null);
        results.setResult(submitted);
        ExerciseResultView view = viewFor(results);
        onEdt(() -> {
            view.displayResult(submitted);
            if (invalidScore) {
                submitted.setOverallScore(101.0);
            } else {
                submitted.setUnansweredCount(0);
            }
            view.showLatestResult();
            assertEquals("نتیجہ دکھانے میں مسئلہ پیش آیا۔ دوبارہ کوشش کریں۔", view.getSummaryLabel().getText());
            assertEquals(0, view.getResultsModel().getRowCount());
            return null;
        });
    }

    @Test
    void inconsistentResultIsNotShownAsComplete() throws Exception {
        // Arrange
        ExerciseResultView view = onEdt(ExerciseResultView::new);
        ExerciseResultDTO broken = sampleResult();
        broken.setUnansweredCount(0);

        // Act
        IncompleteResultException error = assertThrows(IncompleteResultException.class,
                () -> view.displayResult(broken));

        // Assert
        assertEquals(0, onEdt(() -> view.getResultsModel().getRowCount()));
        assertTrue(error.getMessage().contains("Submit the exercise again"));
    }

    @Test
    void returnButtonClearsTheResultAndCallsTheChapterNavigation() throws Exception {
        // Arrange
        ExerciseResultBO results = new ExerciseResultBO(null);
        results.setResult(sampleResult());
        ExerciseResultView view = viewFor(results);
        AtomicInteger returns = new AtomicInteger();
        onEdt(() -> {
            view.setOnAllChapters(() -> fail("Expected the chapter reader"));
            view.setOnReturnToChapter(returns::incrementAndGet);
            view.displayResult(results.getLatestResult());
            return null;
        });

        // Act
        onEdt(() -> {
            view.getReturnButton().doClick();
            return null;
        });

        // Assert
        assertNull(results.getLatestResult());
        assertEquals(1, returns.get());
        results.setResult(sampleResult());
        AtomicInteger library = new AtomicInteger();
        onEdt(() -> {
            view.setOnAllChapters(library::incrementAndGet);
            view.displayResult(results.getLatestResult());
            view.getAllChaptersButton().doClick(0);
            return null;
        });
        assertEquals(1, library.get());
        assertEquals(1, returns.get());
        assertNull(results.getLatestResult());
    }

    @Test
    void selectedFeedbackWrapsLongAnswersAndLabelsSkippedSimilarityQuestions() throws Exception {
        ExerciseResultDTO result = sampleResult();
        String longAnswer = String.join(" ", java.util.Collections.nCopies(80, "من فارسی می‌آموزم."));
        result.getQuestionResults().get(3).setLearnerAnswer(longAnswer);
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            view.displayResult(result);
            view.getResultsTable().setRowSelectionInterval(3, 3);
            assertEquals(longAnswer, view.getLearnerAnswerArea().getText());
            assertFalse(view.getUnansweredHint().getParent().isVisible());
            assertTrue(view.getLearnerAnswerArea().getWrapStyleWord());
            assertTrue(view.getLearnerAnswerArea().getLineWrap());
            assertEquals(0, view.getLearnerAnswerArea().getCaretPosition());
            view.getResultsTable().setRowSelectionInterval(2, 2);
            assertEquals("", view.getLearnerAnswerArea().getText());
            assertTrue(view.getUnansweredHint().getParent().isVisible());
            assertEquals("جواب نہیں دیا گیا", view.getUnansweredHint().getText());
            assertEquals(new java.awt.Color(0xEBDCE6), view.getUnansweredHint().getBackground());
            assertEquals("صبح بخیر", view.getModelAnswerArea().getText());
            assertEquals("لکھائی کی مماثلت: ۰٪", view.getDetailScoreLabel().getText());
            assertTrue(!view.getMethodLabel().isVisible());
            view.getDetailsButton().doClick(0);
            assertTrue(view.getMethodLabel().isVisible());
            assertEquals("جواب نہیں دیا، اس لیے صفر نمبر ملے۔", view.getMethodLabel().getText());
            result.getQuestionResults().get(2).setExerciseType(ExerciseType.TRANSLATION);
            view.displayResult(result);
            assertEquals(2, view.getResultsTable().getSelectedRow());
            assertEquals("ترجمے کی مماثلت: ۰٪", view.getDetailScoreLabel().getText());
            assertTrue(!view.getMethodLabel().isVisible());
            view.getDetailsButton().doClick(0);
            assertEquals("جواب نہیں دیا، اس لیے صفر نمبر ملے۔", view.getMethodLabel().getText());
            view.getResultsTable().setRowSelectionInterval(3, 3);
            assertTrue(!view.getMethodLabel().isVisible());
            view.getDetailsButton().doClick(0);
            assertEquals("الفاظ اور ان کی ترتیب ملنے پر نمبر ملے۔", view.getMethodLabel().getText());
            view.getDetailsButton().doClick(0);
            assertTrue(!view.getMethodLabel().isVisible());
            assertEquals("ترجمے کی مماثلت: ۷۵٫۵٪", view.getDetailScoreLabel().getText());
            view.getResultsTable().setRowSelectionInterval(0, 0);
            assertTrue(!view.getDetailsButton().isVisible());
            assertEquals("اسکور: ۱۰۰٪", view.getDetailScoreLabel().getText());
            assertTrue(!view.getMethodLabel().isVisible());
            return null;
        });
    }

    @Test
    void smallWindowFitsBothSimilarityLabelsAndSupportsKeyboardTraversal() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
        onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            javax.swing.JFrame frame = (javax.swing.JFrame)
                    javax.swing.SwingUtilities.getWindowAncestor(view.getResultsTable());
            try {
                view.displayResult(sampleResult());
                frame.setSize(720, 480);
                frame.setVisible(true);
                for (int row : new int[]{2, 3}) {
                    view.getResultsTable().setRowSelectionInterval(row, row);
                    assertTrue(view.getDetailsButton().isShowing());
                    assertTrue(!view.getMethodLabel().isShowing());
                    view.getDetailsButton().doClick(0);
                    frame.validate();
                    for (javax.swing.JLabel label : Arrays.asList(view.getDetailScoreLabel(), view.getMethodLabel())) {
                        assertTrue(label.isShowing());
                        assertTrue(label.getVisibleRect().width >= label.getPreferredSize().width);
                        assertTrue(label.getVisibleRect().height >= label.getPreferredSize().height);
                    }
                }
                for (javax.swing.JComponent control : Arrays.asList(view.getResultsTable(), view.getLearnerAnswerArea())) {
                    assertTrue(control.getFocusTraversalKeys(java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS)
                            .contains(javax.swing.KeyStroke.getKeyStroke("TAB")));
                    assertTrue(control.getFocusTraversalKeys(java.awt.KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS)
                            .contains(javax.swing.KeyStroke.getKeyStroke("shift TAB")));
                }
            } finally {
                frame.dispose();
            }
            return null;
        });
    }

    private static ExerciseResultView viewFor(ExerciseResultBO results) throws Exception {
        BusinessFacade facade = new BusinessFacade(null, null, null, null, null, null, null,
                null, null, null, null, null, results);
        return onEdt(() -> {
            ExerciseResultView view = new ExerciseResultView();
            view.setBusinessFacade(facade);
            return view;
        });
    }

    private static ExerciseResultDTO sampleResult() {
        List<QuestionResultDTO> questions = Arrays.asList(
                new QuestionResultDTO("q1", ExerciseType.MULTIPLE_CHOICE, "Pick the correct word", 1,
                        "آب", "آب", 100.0, QuestionStatus.CORRECT, null),
                new QuestionResultDTO("q2", ExerciseType.SENTENCE_COMPLETION, "Complete the sentence", 2,
                        "نان", "آب", 0.0, QuestionStatus.INCORRECT, null),
                new QuestionResultDTO("q3", ExerciseType.PERSIAN_TYPING, "Type the model phrase", 3,
                        "", "صبح بخیر", 0.0, QuestionStatus.UNANSWERED, null),
                new QuestionResultDTO("q4", ExerciseType.TRANSLATION, "Translate to Urdu", 4,
                        "میں اسکول جاتا ہوں", "میں اسکول جاتا ہوں", 75.5, QuestionStatus.SIMILARITY_BASED, "BLEU"));
        return new ExerciseResultDTO("chapter-1", "سبق اول", 43.875, 4, 3, 1, questions);
    }
}
