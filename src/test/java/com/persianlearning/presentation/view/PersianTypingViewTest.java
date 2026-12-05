package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.bo.PersianTypingBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.Chapter;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless unit test suite for PersianTypingView (UC-09 - Member 1).
 * Tests table loading, form editing, alternative answers, order manipulation, and observer updates.
 */
public class PersianTypingViewTest {

    private InMemoryDALFacade dalFacade;
    private BusinessFacade businessFacade;
    private PersianTypingBO persianTypingBO;
    private PersianTypingView view;

    private static final String CH_ID = "ch-pt-view-1";
    private static final String CH_TITLE = "فصل اول: تایپ فارسی";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));

        ChapterBO chapterBO = new ChapterBO(dalFacade);
        ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
        ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
        GlossaryBO glossaryBO = new GlossaryBO(dalFacade);
        persianTypingBO = new PersianTypingBO(dalFacade);

        businessFacade = new BusinessFacade(
                chapterBO,
                structureBO,
                contentBO,
                glossaryBO,
                null,
                null,
                null,
                null,
                null,
                persianTypingBO,
                null,
                null
        );

        view = new PersianTypingView();
        view.setBusinessFacade(businessFacade);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        businessFacade = null;
        persianTypingBO = null;
        view = null;
    }

    @Test
    @DisplayName("openForChapter loads existing Persian typing questions into table")
    public void testOpenForChapterLoadsQuestions() {
        businessFacade.createPersianTypingQuestion(CH_ID, "سوال اول", "کتاب", null);
        businessFacade.createPersianTypingQuestion(CH_ID, "سوال دوم", "دفتر", null);

        view.openForChapter(CH_ID, CH_TITLE);

        assertEquals(2, view.getQuestionsModel().getRowCount());
        assertEquals("سوال اول", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("کتاب", view.getQuestionsModel().getValueAt(0, 3));
        assertEquals("سوال دوم", view.getQuestionsModel().getValueAt(1, 2));
        assertEquals("دفتر", view.getQuestionsModel().getValueAt(1, 3));
    }

    @Test
    @DisplayName("Adding, reordering, and removing alternative answers in editor table")
    public void testAddAndReorderAlternatives() {
        view.openForChapter(CH_ID, CH_TITLE);

        view.addAlternative("متبادل اول");
        view.addAlternative("متبادل دوم");

        assertEquals(2, view.getAlternativesModel().getRowCount());
        assertEquals(1, view.getAlternativesModel().getValueAt(0, 0));
        assertEquals("متبادل اول", view.getAlternativesModel().getValueAt(0, 1));
        assertEquals(2, view.getAlternativesModel().getValueAt(1, 0));
        assertEquals("متبادل دوم", view.getAlternativesModel().getValueAt(1, 1));

        // Move second alternative up
        view.moveAlternativeUp(1);
        assertEquals("متبادل دوم", view.getAlternativesModel().getValueAt(0, 1));
        assertEquals("متبادل اول", view.getAlternativesModel().getValueAt(1, 1));

        // Move first alternative back down
        view.moveAlternativeDown(0);
        assertEquals("متبادل اول", view.getAlternativesModel().getValueAt(0, 1));
        assertEquals("متبادل دوم", view.getAlternativesModel().getValueAt(1, 1));

        // Remove an alternative
        view.removeAlternative(0);
        assertEquals(1, view.getAlternativesModel().getRowCount());
        assertEquals("متبادل دوم", view.getAlternativesModel().getValueAt(0, 1));
    }

    @Test
    @DisplayName("Save new Persian typing question from form fields")
    public void testSaveNewQuestionViaForm() {
        view.openForChapter(CH_ID, CH_TITLE);

        view.getPromptField().setText("ترجمه کلمه کتاب");
        view.getModelAnswerField().setText("کتاب");
        view.addAlternative("کتاب ها");

        view.saveQuestion();

        assertEquals(1, view.getQuestionsModel().getRowCount());
        assertEquals("ترجمه کلمه کتاب", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("کتاب", view.getQuestionsModel().getValueAt(0, 3));
        assertEquals(1, view.getQuestionsModel().getValueAt(0, 4));
        assertNull(view.getEditingQuestionId());
    }

    @Test
    @DisplayName("Selecting a question populates the form and alternative answers")
    public void testSelectQuestionPopulatesForm() {
        List<AlternativePersianTyping> alts = new ArrayList<>();
        alts.add(new AlternativePersianTyping(null, null, "آلترناتیو ۱", 0));
        businessFacade.createPersianTypingQuestion(CH_ID, "سوال متن", "جواب اصلی", alts);

        view.openForChapter(CH_ID, CH_TITLE);
        assertEquals(1, view.getQuestionsModel().getRowCount());

        view.getQuestionsTable().setRowSelectionInterval(0, 0);

        assertEquals("سوال متن", view.getPromptField().getText());
        assertEquals("جواب اصلی", view.getModelAnswerField().getText());
        assertEquals(1, view.getAlternativesModel().getRowCount());
        assertEquals("آلترناتیو ۱", view.getAlternativesModel().getValueAt(0, 1));
        assertNotNull(view.getEditingQuestionId());
    }

    @Test
    @DisplayName("Update existing Persian typing question via form")
    public void testUpdateQuestionViaForm() {
        businessFacade.createPersianTypingQuestion(CH_ID, "متن اولیه", "جواب اولیه", null);
        view.openForChapter(CH_ID, CH_TITLE);

        view.getQuestionsTable().setRowSelectionInterval(0, 0);
        view.getPromptField().setText("متن ویرایش شده");
        view.getModelAnswerField().setText("جواب ویرایش شده");
        view.addAlternative("متبادل جدید");

        view.saveQuestion();

        assertEquals(1, view.getQuestionsModel().getRowCount());
        assertEquals("متن ویرایش شده", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("جواب ویرایش شده", view.getQuestionsModel().getValueAt(0, 3));
        assertEquals(1, view.getQuestionsModel().getValueAt(0, 4));
    }

    @Test
    @DisplayName("Move question up and down resequences display order")
    public void testMoveQuestionUpAndDown() {
        businessFacade.createPersianTypingQuestion(CH_ID, "سوال اول", "الف", null);
        businessFacade.createPersianTypingQuestion(CH_ID, "سوال دوم", "ب", null);
        view.openForChapter(CH_ID, CH_TITLE);

        view.getQuestionsTable().setRowSelectionInterval(1, 1);
        view.moveQuestionUp();

        assertEquals("سوال دوم", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("سوال اول", view.getQuestionsModel().getValueAt(1, 2));

        view.getQuestionsTable().setRowSelectionInterval(0, 0);
        view.moveQuestionDown();

        assertEquals("سوال اول", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("سوال دوم", view.getQuestionsModel().getValueAt(1, 2));
    }

    @Test
    @DisplayName("Clear form resets inputs and selection")
    public void testClearFormResetsState() {
        view.openForChapter(CH_ID, CH_TITLE);
        view.getPromptField().setText("تست");
        view.getModelAnswerField().setText("تست جواب");
        view.addAlternative("متن");

        view.clearForm();

        assertEquals("", view.getPromptField().getText());
        assertEquals("", view.getModelAnswerField().getText());
        assertEquals(0, view.getAlternativesModel().getRowCount());
        assertNull(view.getEditingQuestionId());
    }

    @Test
    @DisplayName("Save with blank prompt shows validation error")
    public void testSaveBlankPromptShowsError() {
        view.openForChapter(CH_ID, CH_TITLE);
        view.getPromptField().setText("   ");
        view.getModelAnswerField().setText("جواب");

        view.saveQuestion();

        assertTrue(view.getStatusLabel().getText().startsWith("Error:"));
        assertEquals(0, view.getQuestionsModel().getRowCount());
    }

    @Test
    @DisplayName("Observer update triggers reload")
    public void testObserverUpdateTriggersReload() {
        view.openForChapter(CH_ID, CH_TITLE);
        assertEquals(0, view.getQuestionsModel().getRowCount());

        // Update through BO which notifies observers
        persianTypingBO.createQuestion(CH_ID, "سوال جدید", "مدل", null);
        view.update(persianTypingBO);

        if (javax.swing.SwingUtilities.isEventDispatchThread()) {
            view.loadQuestions();
        } else {
            try {
                javax.swing.SwingUtilities.invokeAndWait(new Runnable() {
                    @Override
                    public void run() {
                        // Flushes EDT queue
                    }
                });
            } catch (Exception e) {
                view.loadQuestions();
            }
        }
        assertEquals(1, view.getQuestionsModel().getRowCount());
    }

    @Test
    @DisplayName("Adding duplicate alternative is rejected with error status")
    public void testAddDuplicateAlternativeRejected() {
        view.openForChapter(CH_ID, CH_TITLE);

        boolean first = view.addAlternative("کتاب اول");
        assertTrue(first);
        assertEquals(1, view.getAlternativesModel().getRowCount());

        // Attempting to add the exact same alternative again
        boolean second = view.addAlternative("کتاب اول");
        assertFalse(second);
        assertEquals(1, view.getAlternativesModel().getRowCount());
        assertTrue(view.getStatusLabel().getText().startsWith("Error:"));
    }

    @Test
    @DisplayName("Adding alternative equivalent to model answer is rejected")
    public void testAddAlternativeMatchingModelAnswerRejected() {
        view.openForChapter(CH_ID, CH_TITLE);
        view.getModelAnswerField().setText("دفتر");

        boolean added = view.addAlternative("دفتر");
        assertFalse(added);
        assertEquals(0, view.getAlternativesModel().getRowCount());
        assertTrue(view.getStatusLabel().getText().startsWith("Error:"));
    }

    @Test
    public void failedReadRestoresSelectionAndKeepsTheEditableAnswer() {
        view.setBusinessFacade(new BusinessFacade(null, null, null, null) {
            private boolean rejectList;
            @Override public java.util.List<com.persianlearning.dto.QuestionDTO> getPersianTypingQuestions(String chapter) {
                if (rejectList) throw new IllegalStateException("Read unavailable");
                return java.util.Arrays.asList(
                        new com.persianlearning.dto.QuestionDTO("a", chapter, com.persianlearning.dto.ExerciseType.PERSIAN_TYPING, "First", 1),
                        new com.persianlearning.dto.QuestionDTO("b", chapter, com.persianlearning.dto.ExerciseType.PERSIAN_TYPING, "Second", 2));
            }
            @Override public com.persianlearning.dto.PersianTypingQuestion getPersianTypingQuestion(String id) {
                if ("b".equals(id)) {
                    rejectList = true;
                    throw new IllegalStateException("Question unavailable");
                }
                return new com.persianlearning.dto.PersianTypingQuestion("a", CH_ID, "First", 1, "model");
            }
        });
        view.openForChapter(CH_ID, CH_TITLE);
        view.getQuestionsTable().setRowSelectionInterval(0, 0);
        view.getPromptField().setText("Draft for first question");
        view.getQuestionsTable().setRowSelectionInterval(1, 1);
        assertEquals(0, view.getQuestionsTable().getSelectedRow());
        assertEquals("a", view.getEditingQuestionId());
        assertEquals("Draft for first question", view.getPromptField().getText());
        view.loadQuestions();
        assertTrue(view.getStatusLabel().getText().contains("out of date"));
        assertEquals(2, view.getQuestionsModel().getRowCount());
        view.openForChapter("other", "Other chapter");
        assertEquals(0, view.getQuestionsModel().getRowCount());
    }
}
