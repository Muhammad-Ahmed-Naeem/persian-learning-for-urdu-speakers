package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.*;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.dto.*;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit test suite for ExerciseAttemptView (UC-11 - Member 2).
 * Verifies question loading, response preservation, and navigation.
 */
public class ExerciseAttemptViewTest {

    private InMemoryDALFacade dalFacade;
    private BusinessFacade businessFacade;
    private ExerciseAttemptView view;

    private static final String CH_ID = "view-ch-1";
    private static final String CH_TITLE = "فصل اول";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        dalFacade.saveConfiguredTypes(CH_ID, Arrays.asList(ExerciseType.TRANSLATION, ExerciseType.PERSIAN_TYPING));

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
}
