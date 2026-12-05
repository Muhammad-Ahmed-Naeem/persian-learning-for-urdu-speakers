package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.bo.TranslationBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit test suite for TranslationView (UC-08 - Member 4).
 * Tests UI operations, form validation responses, alternative table editing, reordering, and deletion.
 */
public class TranslationViewTest {

    private InMemoryDALFacade dalFacade;
    private BusinessFacade businessFacade;
    private TranslationView view;

    private static final String CH_ID = "ch-view-1";
    private static final String CH_TITLE = "فصل اول: ترجمه";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));

        ChapterBO chapterBO = new ChapterBO(dalFacade);
        ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
        ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
        GlossaryBO glossaryBO = new GlossaryBO(dalFacade);
        TranslationBO translationBO = new TranslationBO(dalFacade);

        businessFacade = new BusinessFacade(
                chapterBO,
                structureBO,
                contentBO,
                glossaryBO,
                null,
                null,
                null,
                null,
                translationBO
        );

        view = new TranslationView();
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
    @DisplayName("openForChapter loads existing translation questions into table")
    public void testOpenForChapterLoadsQuestions() {
        businessFacade.createTranslationQuestion(CH_ID, "سوال اول", "من می‌روم", "میں جاتا ہوں", null);
        businessFacade.createTranslationQuestion(CH_ID, "سوال دوم", "او می‌آید", "وہ آتا ہے", null);

        view.openForChapter(CH_ID, CH_TITLE);

        assertEquals(2, view.getQuestionsModel().getRowCount());
        assertEquals("سوال اول", view.getQuestionsModel().getValueAt(0, 2));
        assertEquals("سوال دوم", view.getQuestionsModel().getValueAt(1, 2));
    }

    @Test
    @DisplayName("Adding and reordering alternatives in the editor table")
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

        // Remove an alternative
        view.removeAlternative(0);
        assertEquals(1, view.getAlternativesModel().getRowCount());
        assertEquals("متبادل اول", view.getAlternativesModel().getValueAt(0, 1));
        assertEquals(1, view.getAlternativesModel().getValueAt(0, 0));
    }

    @Test
    @DisplayName("Saving valid question adds it to questions table and clears editor")
    public void testSaveValidQuestion() {
        view.openForChapter(CH_ID, CH_TITLE);

        view.getPromptField().setText("جمله را ترجمه کنید");
        view.getSourceTextField().setText("کتاب روی میز است.");
        view.getModelTranslationField().setText("کتاب میز پر ہے۔");
        view.addAlternative("کتاب میز کے اوپر رکھی ہے۔");

        view.saveQuestion();

        assertEquals(1, view.getQuestionsModel().getRowCount());
        assertEquals("کتاب روی میز است.", view.getQuestionsModel().getValueAt(0, 3));
        assertEquals("کتاب میز پر ہے۔", view.getQuestionsModel().getValueAt(0, 4));
        assertEquals(1, view.getQuestionsModel().getValueAt(0, 5)); // 1 alt

        // Fields should be cleared after successful save
        assertEquals("", view.getPromptField().getText());
        assertEquals("", view.getSourceTextField().getText());
        assertEquals("", view.getModelTranslationField().getText());
        assertEquals(0, view.getAlternativesModel().getRowCount());
    }

    @Test
    @DisplayName("BR-16: Saving invalid question reports error and preserves entered fields")
    public void testSaveInvalidQuestionPreservesFields() {
        view.openForChapter(CH_ID, CH_TITLE);

        view.getPromptField().setText("عنوان");
        view.getSourceTextField().setText(""); // invalid blank source
        view.getModelTranslationField().setText("ترجمہ");

        view.saveQuestion();

        // Check error reported in status label
        assertTrue(view.getStatusLabel().getText().startsWith("Error:"));
        // Check fields are preserved
        assertEquals("عنوان", view.getPromptField().getText());
        assertEquals("ترجمہ", view.getModelTranslationField().getText());
        assertEquals(0, view.getQuestionsModel().getRowCount());
    }

    @Test
    @DisplayName("Selecting a question from the table loads its data for editing")
    public void testSelectQuestionLoadsIntoEditor() {
        businessFacade.createTranslationQuestion(CH_ID, "سوال الف", "متن الف", "جواب الف", null);
        view.openForChapter(CH_ID, CH_TITLE);

        view.getQuestionsTable().setRowSelectionInterval(0, 0);

        assertEquals("سوال الف", view.getPromptField().getText());
        assertEquals("متن الف", view.getSourceTextField().getText());
        assertEquals("جواب الف", view.getModelTranslationField().getText());
        assertNotNull(view.getEditingQuestionId());
    }

    @Test
    @DisplayName("Clear form resets editor state")
    public void testClearForm() {
        view.openForChapter(CH_ID, CH_TITLE);
        view.getPromptField().setText("متن آزمایشی");
        view.addAlternative("متبادل");

        view.clearForm();

        assertEquals("", view.getPromptField().getText());
        assertEquals(0, view.getAlternativesModel().getRowCount());
        assertNull(view.getEditingQuestionId());
    }

    @Test
    public void failedReadRestoresSelectionAndKeepsTheEditableAnswer() {
        view.setBusinessFacade(new BusinessFacade(null, null, null, null) {
            private boolean rejectList;
            @Override public java.util.List<com.persianlearning.dto.QuestionDTO> getTranslationQuestions(String chapter) {
                if (rejectList) throw new IllegalStateException("Read unavailable");
                return java.util.Arrays.asList(
                        new com.persianlearning.dto.QuestionDTO("a", chapter, com.persianlearning.dto.ExerciseType.TRANSLATION, "First", 1),
                        new com.persianlearning.dto.QuestionDTO("b", chapter, com.persianlearning.dto.ExerciseType.TRANSLATION, "Second", 2));
            }
            @Override public com.persianlearning.dto.TranslationQuestion getTranslationQuestion(String id) {
                if ("b".equals(id)) {
                    rejectList = true;
                    throw new IllegalStateException("Question unavailable");
                }
                return new com.persianlearning.dto.TranslationQuestion("a", CH_ID, "First", 1, "source", "model");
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
