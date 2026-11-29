package com.persianlearning.main;

import javax.swing.SwingUtilities;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.EvaluationBO;
import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.bo.ExerciseConfigBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.bo.MatchingBO;
import com.persianlearning.business.bo.McqBO;
import com.persianlearning.business.bo.PersianTypingBO;
import com.persianlearning.business.bo.SentenceCompletionBO;
import com.persianlearning.business.bo.TranslationBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.dal.dao.IAlternativeAnswerDAO;
import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.dal.dao.IExerciseConfigDAO;
import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.dal.dao.IQuestionDAO;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dal.factory.AbstractDAOFactory;
import com.persianlearning.dal.factory.IDAOFactory;
import com.persianlearning.presentation.view.AdminView;
import com.persianlearning.presentation.view.AppTheme;
import com.persianlearning.presentation.view.ChapterContentView;
import com.persianlearning.presentation.view.ChapterStructureView;
import com.persianlearning.presentation.view.ChapterView;
import com.persianlearning.presentation.view.ExerciseAttemptView;
import com.persianlearning.presentation.view.ExerciseManagementView;
import com.persianlearning.presentation.view.ExerciseResultView;
import com.persianlearning.presentation.view.GlossaryView;
import com.persianlearning.presentation.view.LearnerChapterView;
import com.persianlearning.presentation.view.McqView;
import com.persianlearning.presentation.view.PersianTypingView;
import com.persianlearning.presentation.view.RoleSelectionView;
import com.persianlearning.presentation.view.SentenceCompletionView;
import com.persianlearning.presentation.view.TranslationView;
import com.persianlearning.presentation.view.VocabularyMatchingView;

public class AppMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.apply();
            // 1. DAL Layer initialization (Abstract Factory + Facade)
            IDAOFactory factory = AbstractDAOFactory.getInstance();

            IChapterDAO chapterDAO = factory.createChapterDAO();
            IChapterComponentDAO componentDAO = factory.createChapterComponentDAO();
            IGlossaryEntryDAO glossaryDAO = factory.createGlossaryEntryDAO();

            IQuestionDAO questionDAO = factory.createQuestionDAO();
            IMcqOptionDAO mcqOptionDAO = factory.createMcqOptionDAO();
            IMatchingPairDAO matchingPairDAO = factory.createMatchingPairDAO();
            IAlternativeAnswerDAO alternativeAnswerDAO = factory.createAlternativeAnswerDAO();
            IExerciseConfigDAO exerciseConfigDAO = factory.createExerciseConfigDAO();

            // DAL Facade (retained between BLL and DAL)
            IDALFacade dalFacade = new DALFacade(
                    chapterDAO, componentDAO, glossaryDAO,
                    questionDAO, mcqOptionDAO, matchingPairDAO, alternativeAnswerDAO, exerciseConfigDAO,
                    factory.createLearnerChapterDAO(), factory.createExerciseAttemptDAO(), null
            );

            // 2. Business Objects (encapsulated in BLL)
            ChapterBO chapterBO = new ChapterBO(dalFacade);
            ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
            ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
            GlossaryBO glossaryBO = new GlossaryBO(dalFacade);

            McqBO mcqBO = new McqBO(dalFacade);
            MatchingBO matchingBO = new MatchingBO(dalFacade);
            SentenceCompletionBO sentenceCompletionBO = new SentenceCompletionBO(dalFacade);
            TranslationBO translationBO = new TranslationBO(dalFacade);
            ExerciseConfigBO exerciseConfigBO = new ExerciseConfigBO(dalFacade);

            // Iteration 3 BO additions
            PersianTypingBO persianTypingBO = new PersianTypingBO(dalFacade);
            LearnerChapterBO learnerChapterBO = new LearnerChapterBO(dalFacade);
            EvaluationBO evaluationBO = new EvaluationBO(dalFacade);
            ExerciseAttemptBO exerciseAttemptBO = new ExerciseAttemptBO(dalFacade, evaluationBO);
            ExerciseResultBO exerciseResultBO = new ExerciseResultBO(dalFacade);

            // 3. Business Facade (Sole entry point from Presentation to Business Logic Layer)
            IBusinessFacade businessFacade = new BusinessFacade(
                    chapterBO, structureBO, contentBO, glossaryBO,
                    exerciseConfigBO, mcqBO, matchingBO, sentenceCompletionBO, translationBO,
                    persianTypingBO, learnerChapterBO, exerciseAttemptBO, exerciseResultBO
            );

            // 4. Presentation Layer (Views talk ONLY to IBusinessFacade)
            AdminView adminView = new AdminView();
            ChapterView chapterView = new ChapterView();
            ChapterStructureView structureView = new ChapterStructureView();
            ChapterContentView contentView = new ChapterContentView();
            GlossaryView glossaryView = new GlossaryView();

            ExerciseManagementView exerciseManagementView = new ExerciseManagementView();
            McqView mcqView = new McqView();
            VocabularyMatchingView matchingView = new VocabularyMatchingView();
            SentenceCompletionView sentenceCompletionView = new SentenceCompletionView();
            TranslationView translationView = new TranslationView();

            // Iteration 3 Presentation Views
            PersianTypingView persianTypingView = new PersianTypingView();
            LearnerChapterView learnerChapterView = new LearnerChapterView();
            ExerciseAttemptView exerciseAttemptView = new ExerciseAttemptView();
            ExerciseResultView exerciseResultView = new ExerciseResultView();

            // Wire BusinessFacade to Views
            adminView.setBusinessFacade(businessFacade);
            chapterView.setBusinessFacade(businessFacade);
            structureView.setBusinessFacade(businessFacade);
            contentView.setBusinessFacade(businessFacade);
            glossaryView.setBusinessFacade(businessFacade);

            exerciseManagementView.setBusinessFacade(businessFacade);
            mcqView.setBusinessFacade(businessFacade);
            matchingView.setBusinessFacade(businessFacade);
            sentenceCompletionView.setBusinessFacade(businessFacade);
            translationView.setBusinessFacade(businessFacade);
            persianTypingView.setBusinessFacade(businessFacade);

            learnerChapterView.setBusinessFacade(businessFacade);
            exerciseAttemptView.setBusinessFacade(businessFacade);
            exerciseResultView.setBusinessFacade(businessFacade);

            // Wire sub-views into ExerciseManagementView
            exerciseManagementView.setMcqView(mcqView);
            exerciseManagementView.setVocabularyMatchingView(matchingView);
            exerciseManagementView.setSentenceCompletionView(sentenceCompletionView);
            exerciseManagementView.setTranslationView(translationView);
            exerciseManagementView.setPersianTypingView(persianTypingView);

            // Return to exercise management view when closing an exercise sub-view
            Runnable returnToExerciseManagement = () -> exerciseManagementView.setVisible(true);
            mcqView.setOnBack(returnToExerciseManagement);
            matchingView.setOnBack(returnToExerciseManagement);
            sentenceCompletionView.setOnBack(returnToExerciseManagement);
            translationView.setOnBack(returnToExerciseManagement);
            persianTypingView.setOnBack(returnToExerciseManagement);

            // Learner flow navigation callbacks
            learnerChapterView.setOnProceedToExercise(() -> {
                learnerChapterView.setVisible(false);
                exerciseAttemptView.startAttemptForChapter(
                        learnerChapterView.getSelectedChapterId(),
                        learnerChapterView.getSelectedChapterTitle()
                );
            });

            exerciseAttemptView.setOnBackToChapter(() -> {
                exerciseAttemptView.setVisible(false);
                learnerChapterView.showPortal();
            });

            exerciseAttemptView.setOnSubmissionSuccess(() -> {
                exerciseResultView.showLatestResult();
            });

            exerciseResultView.setOnReturnToChapter(() -> {
                exerciseResultView.setVisible(false);
                learnerChapterView.showPortal();
            });

            // Wire Views into Admin Dashboard
            adminView.setChapterView(chapterView);
            adminView.setStructureView(structureView);
            adminView.setContentView(contentView);
            adminView.setGlossaryView(glossaryView);
            adminView.setExerciseManagementView(exerciseManagementView);

            // Register ChapterView as Pull-style Observer of Chapter updates via BusinessFacade
            businessFacade.addChapterObserver(chapterView);
            businessFacade.addChapterObserver(adminView);
            businessFacade.addChapterObserver(structureView);
            businessFacade.addChapterObserver(contentView);
            businessFacade.addChapterObserver(glossaryView);
            businessFacade.addChapterObserver(exerciseManagementView);
            businessFacade.addChapterObserver(learnerChapterView);
            businessFacade.addStructureObserver(structureView);
            businessFacade.addContentObserver(contentView);
            businessFacade.addGlossaryObserver(glossaryView);
            businessFacade.addExerciseObserver(exerciseManagementView);
            businessFacade.addMcqObserver(mcqView);
            businessFacade.addMatchingObserver(matchingView);
            businessFacade.addSentenceObserver(sentenceCompletionView);
            businessFacade.addTranslationObserver(translationView);
            businessFacade.addPersianTypingObserver(persianTypingView);
            businessFacade.addLearnerChapterObserver(learnerChapterView);
            businessFacade.addExerciseAttemptObserver(exerciseAttemptView);
            businessFacade.addExerciseResultObserver(exerciseResultView);

            businessFacade.publishChapters();

            RoleSelectionView roleSelectionView = new RoleSelectionView();
            roleSelectionView.setOnOpenAdmin(() -> adminView.showMainMenu());
            roleSelectionView.setOnOpenLearner(() -> learnerChapterView.showPortal());
            adminView.setOnBackToPortalSelection(() -> roleSelectionView.showView());
            learnerChapterView.setOnBack(() -> {
                learnerChapterView.setVisible(false);
                roleSelectionView.showView();
            });

            adminView.wireBackNavigation();
            roleSelectionView.showView();
        });
    }
}
