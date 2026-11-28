package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.List;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;

// UC-11: Evaluation Engine
// Implements type-specific automatic evaluation and overall arithmetic mean score calculation
public class EvaluationBO {

    private final IDALFacade dalFacade;

    public EvaluationBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    // UC-11: evaluate active attempt and compute unrounded arithmetic mean score (SRS 6.3)
    public ExerciseResultDTO evaluateAttempt(ActiveAttemptDTO attempt, List<Question> configuredQuestions, String chapterTitle) {
        // TODO: UC-11 iterate configuredQuestions and evaluate each question
        // Calculate overall score as sum of question percentage scores divided by total questions
        // Construct and return complete ExerciseResultDTO
        List<QuestionResultDTO> results = new ArrayList<>();
        String chId = "";
        if (attempt != null && attempt.getChapterId() != null) {
            chId = attempt.getChapterId();
        }
        return new ExerciseResultDTO(
                chId,
                chapterTitle,
                0.0,
                0,
                0,
                0,
                results
        );
    }

    // UC-11: evaluate question using rule for its exercise type (SRS 5.3 FR-EA-12)
    public QuestionResultDTO evaluateQuestion(Question question, LearnerResponseDTO response) {
        // TODO: UC-11 dispatch to type-specific evaluation methods below
        String qId = "";
        com.persianlearning.dto.ExerciseType exType = null;
        String prompt = "";
        int order = 0;
        if (question != null) {
            qId = question.getQuestionId();
            exType = question.getExerciseType();
            prompt = question.getPrompt();
            order = question.getDisplayOrder();
        }
        return new QuestionResultDTO(
                qId,
                exType,
                prompt,
                order,
                "",
                "",
                0.0,
                QuestionStatus.UNANSWERED,
                null
        );
    }

    // UC-11: Section 5.4 Multiple-Choice Evaluation (100 for correct option else 0)
    public QuestionResultDTO evaluateMultipleChoice(Question q, LearnerResponseDTO response) {
        // TODO: UC-11 compare selected option with correct McqOption from dalFacade
        return null;
    }

    // UC-11: Section 5.5 Vocabulary-Matching Evaluation (correct pairs / total pairs * 100)
    public QuestionResultDTO evaluateMatching(Question q, LearnerResponseDTO response) {
        // TODO: UC-11 compare matched pairs with configured pairs from dalFacade
        return null;
    }

    // UC-11: Section 5.6 Sentence-Completion Evaluation (100 for normalized exact match else 0)
    public QuestionResultDTO evaluateSentenceCompletion(Question q, LearnerResponseDTO response) {
        // TODO: UC-11 normalize response and compare with accepted completions
        return null;
    }

    // UC-11: Section 5.7 Translation Evaluation (highest smoothed sentence BLEU * 100)
    public QuestionResultDTO evaluateTranslation(Question q, LearnerResponseDTO response) {
        // TODO: UC-11 calculate BLEU using BleuCalculator against accepted translations
        return null;
    }

    // UC-11: Section 5.8 Persian-Typing Evaluation (highest normalized Levenshtein * 100)
    public QuestionResultDTO evaluatePersianTyping(Question q, LearnerResponseDTO response) {
        // TODO: UC-11 calculate similarity using LevenshteinCalculator against accepted answers
        return null;
    }
}
