package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.persianlearning.business.evaluation.BleuCalculator;
import com.persianlearning.business.evaluation.LevenshteinCalculator;
import com.persianlearning.business.validation.TextNormalizer;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;

// UC-11: Evaluation Engine
// Implements type-specific automatic evaluation and overall arithmetic mean score calculation
public class EvaluationBO {

    private final IDALFacade dalFacade;

    public EvaluationBO(IDALFacade dalFacade) {
        // dalFacade inject hota hai taake question ke model/accepted answers access ho sakein
        this.dalFacade = dalFacade;
    }

    // UC-11: evaluate active attempt and compute unrounded arithmetic mean score (SRS 6.3)
    public ExerciseResultDTO evaluateAttempt(ActiveAttemptDTO attempt, List<Question> configuredQuestions, String chapterTitle) {
        if (configuredQuestions == null || configuredQuestions.isEmpty()) {
            return new ExerciseResultDTO(
                    (attempt != null) ? attempt.getChapterId() : "",
                    (chapterTitle != null) ? chapterTitle : "",
                    0.0,
                    0,
                    0,
                    0,
                    Collections.emptyList()
            );
        }

        List<QuestionResultDTO> results = new ArrayList<>();
        double scoreSum = 0.0;
        int answeredCount = 0;
        int unansweredCount = 0;

        // har configured question ko evaluate karte hain in configured display order
        for (Question q : configuredQuestions) {
            LearnerResponseDTO resp = null;
            if (attempt != null) {
                resp = attempt.getResponse(q.getQuestionId());
            }

            QuestionResultDTO qRes = evaluateQuestion(q, resp);
            results.add(qRes);

            // score sum mein add karte hain for overall arithmetic mean calculation
            scoreSum += qRes.getScore();

            if (qRes.getStatus() == QuestionStatus.UNANSWERED) {
                unansweredCount++;
            } else {
                answeredCount++;
            }
        }

        int totalQuestions = configuredQuestions.size();
        // SRS 6.3: unrounded arithmetic mean score calculation (sum of percentage scores / total questions)
        double overallScore = (totalQuestions > 0) ? (scoreSum / (double) totalQuestions) : 0.0;
        // clamp overall score between 0 and 100 (BR-10)
        overallScore = Math.max(0.0, Math.min(100.0, overallScore));

        String chId = (attempt != null && attempt.getChapterId() != null) ? attempt.getChapterId() : "";

        return new ExerciseResultDTO(
                chId,
                (chapterTitle != null) ? chapterTitle : "",
                overallScore,
                totalQuestions,
                answeredCount,
                unansweredCount,
                results
        );
    }

    // UC-11: evaluate question using rule for its exercise type (SRS 5.3 FR-EA-12)
    public QuestionResultDTO evaluateQuestion(Question question, LearnerResponseDTO response) {
        if (question == null) {
            return new QuestionResultDTO("", null, "", 0, "", "", 0.0, QuestionStatus.UNANSWERED, null);
        }

        ExerciseType type = question.getExerciseType();
        if (type == null) {
            return new QuestionResultDTO(question.getQuestionId(), null, question.getPrompt(), question.getDisplayOrder(), "", "", 0.0, QuestionStatus.UNANSWERED, null);
        }

        switch (type) {
            case MULTIPLE_CHOICE:
                return evaluateMultipleChoice(question, response);
            case VOCABULARY_MATCHING:
                return evaluateMatching(question, response);
            case SENTENCE_COMPLETION:
                return evaluateSentenceCompletion(question, response);
            case TRANSLATION:
                return evaluateTranslation(question, response);
            case PERSIAN_TYPING:
                return evaluatePersianTyping(question, response);
            default:
                return new QuestionResultDTO(question.getQuestionId(), type, question.getPrompt(), question.getDisplayOrder(), "", "", 0.0, QuestionStatus.UNANSWERED, null);
        }
    }

    // UC-11: Section 5.4 Multiple-Choice Evaluation (100 for correct option else 0)
    public QuestionResultDTO evaluateMultipleChoice(Question q, LearnerResponseDTO response) {
        String qId = q.getQuestionId();
        List<McqOption> options = (dalFacade != null) ? dalFacade.getOptionsByQuestionId(qId) : Collections.emptyList();

        // correct option aur model answer find karte hain
        String correctOptionId = null;
        String modelAnswerText = "";
        for (McqOption opt : options) {
            if (opt.isCorrect()) {
                correctOptionId = opt.getOptionId();
                modelAnswerText = opt.getOptionText();
                break;
            }
        }

        // check if unanswered
        boolean isUnanswered = (response == null || response.getSelectedOptionId() == null || response.getSelectedOptionId().trim().isEmpty());
        if (isUnanswered) {
            // FR-ME-03: unanswered option receives score of zero
            return new QuestionResultDTO(
                    qId,
                    ExerciseType.MULTIPLE_CHOICE,
                    q.getPrompt(),
                    q.getDisplayOrder(),
                    "",
                    modelAnswerText,
                    0.0,
                    QuestionStatus.UNANSWERED,
                    null
            );
        }

        String selectedId = response.getSelectedOptionId().trim();
        String learnerAnswerText = "";
        for (McqOption opt : options) {
            if (opt.getOptionId().equals(selectedId)) {
                learnerAnswerText = opt.getOptionText();
                break;
            }
        }

        // FR-ME-01 & FR-ME-02: compare selected option with correct option
        boolean isCorrect = (correctOptionId != null && correctOptionId.equals(selectedId));
        double score = isCorrect ? 100.0 : 0.0;
        QuestionStatus status = isCorrect ? QuestionStatus.CORRECT : QuestionStatus.INCORRECT;

        return new QuestionResultDTO(
                qId,
                ExerciseType.MULTIPLE_CHOICE,
                q.getPrompt(),
                q.getDisplayOrder(),
                learnerAnswerText,
                modelAnswerText,
                score,
                status,
                null
        );
    }

    // UC-11: Section 5.5 Vocabulary-Matching Evaluation (correct pairs / total pairs * 100)
    public QuestionResultDTO evaluateMatching(Question q, LearnerResponseDTO response) {
        String qId = q.getQuestionId();
        List<MatchingPair> configuredPairs = (dalFacade != null) ? dalFacade.getPairsByQuestionId(qId) : Collections.emptyList();

        // model answer format: pair1, pair2 etc
        StringBuilder modelAnsBuilder = new StringBuilder();
        for (int i = 0; i < configuredPairs.size(); i++) {
            if (i > 0) modelAnsBuilder.append(", ");
            MatchingPair p = configuredPairs.get(i);
            modelAnsBuilder.append(p.getLeftItem()).append(" = ").append(p.getRightItem());
        }
        String modelAnswer = modelAnsBuilder.toString();

        boolean isUnanswered = (response == null || response.getMatchingPairs() == null || response.getMatchingPairs().isEmpty());
        if (isUnanswered) {
            // unanswered question receives 0.0 score
            return new QuestionResultDTO(
                    qId,
                    ExerciseType.VOCABULARY_MATCHING,
                    q.getPrompt(),
                    q.getDisplayOrder(),
                    "",
                    modelAnswer,
                    0.0,
                    QuestionStatus.UNANSWERED,
                    null
            );
        }

        Map<String, String> learnerPairs = response.getMatchingPairs();
        int correctPairsCount = 0;
        StringBuilder learnerAnsBuilder = new StringBuilder();
        int pairIdx = 0;

        for (Map.Entry<String, String> entry : learnerPairs.entrySet()) {
            if (pairIdx > 0) learnerAnsBuilder.append(", ");
            learnerAnsBuilder.append(entry.getKey()).append(" = ").append(entry.getValue());
            pairIdx++;

            // check against configured pairs
            String leftLearner = entry.getKey();
            String rightLearner = entry.getValue();

            for (MatchingPair conf : configuredPairs) {
                if (TextNormalizer.areEquivalent(conf.getLeftItem(), leftLearner)
                        && TextNormalizer.areEquivalent(conf.getRightItem(), rightLearner)) {
                    correctPairsCount++;
                    break;
                }
            }
        }

        int totalConfigured = configuredPairs.size();
        // FR-VE-04: (number of correct pairs / total number of configured pairs) * 100
        double score = (totalConfigured > 0) ? ((double) correctPairsCount / (double) totalConfigured * 100.0) : 0.0;
        score = Math.max(0.0, Math.min(100.0, score));

        QuestionStatus status;
        if (score >= 99.99) {
            status = QuestionStatus.CORRECT;
        } else if (score > 0.0) {
            status = QuestionStatus.INCORRECT; // partially correct is labeled incorrect in objective check
        } else {
            status = QuestionStatus.INCORRECT;
        }

        return new QuestionResultDTO(
                qId,
                ExerciseType.VOCABULARY_MATCHING,
                q.getPrompt(),
                q.getDisplayOrder(),
                learnerAnsBuilder.toString(),
                modelAnswer,
                score,
                status,
                null
        );
    }

    // UC-11: Section 5.6 Sentence-Completion Evaluation (100 for normalized exact match else 0)
    public QuestionResultDTO evaluateSentenceCompletion(Question q, LearnerResponseDTO response) {
        String qId = q.getQuestionId();
        String modelAns = (q.getModelAnswer() != null) ? q.getModelAnswer() : "";

        // check unanswered
        boolean isUnanswered = (response == null || response.getTypedAnswer() == null || response.getTypedAnswer().trim().isEmpty());
        if (isUnanswered) {
            // FR-CE-04: unanswered receives 0
            return new QuestionResultDTO(
                    qId,
                    ExerciseType.SENTENCE_COMPLETION,
                    q.getPrompt(),
                    q.getDisplayOrder(),
                    "",
                    modelAns,
                    0.0,
                    QuestionStatus.UNANSWERED,
                    null
            );
        }

        String learnerTyped = response.getTypedAnswer();
        String normLearner = TextNormalizer.normalize(learnerTyped);

        // accepted completions collect karte hain (model answer + alternatives)
        List<String> accepted = new ArrayList<>();
        if (!modelAns.trim().isEmpty()) {
            accepted.add(modelAns);
        }

        if (dalFacade != null) {
            List<AlternativeCompletion> alts = dalFacade.getCompletionsByQuestionId(qId);
            if (alts != null) {
                for (AlternativeCompletion a : alts) {
                    if (a != null && a.getAlternativeText() != null && !a.getAlternativeText().trim().isEmpty()) {
                        accepted.add(a.getAlternativeText());
                    }
                }
            }
        }

        // FR-CE-02: response equal to any accepted completion after normalization receives 100
        boolean isMatch = false;
        for (String acc : accepted) {
            String normAcc = TextNormalizer.normalize(acc);
            if (normLearner.equals(normAcc)) {
                isMatch = true;
                break;
            }
        }

        double score = isMatch ? 100.0 : 0.0;
        QuestionStatus status = isMatch ? QuestionStatus.CORRECT : QuestionStatus.INCORRECT;

        return new QuestionResultDTO(
                qId,
                ExerciseType.SENTENCE_COMPLETION,
                q.getPrompt(),
                q.getDisplayOrder(),
                learnerTyped,
                modelAns,
                score,
                status,
                null
        );
    }

    // UC-11: Section 5.7 Translation Evaluation (highest smoothed sentence BLEU * 100)
    public QuestionResultDTO evaluateTranslation(Question q, LearnerResponseDTO response) {
        String qId = q.getQuestionId();
        String modelAns = (q.getModelAnswer() != null) ? q.getModelAnswer() : "";

        // check unanswered
        boolean isUnanswered = (response == null || response.getTypedAnswer() == null || response.getTypedAnswer().trim().isEmpty());
        if (isUnanswered) {
            // FR-TE-08: unanswered receives 0
            return new QuestionResultDTO(
                    qId,
                    ExerciseType.TRANSLATION,
                    q.getPrompt(),
                    q.getDisplayOrder(),
                    "",
                    modelAns,
                    0.0,
                    QuestionStatus.UNANSWERED,
                    "BLEU"
            );
        }

        String learnerTyped = response.getTypedAnswer();

        // accepted translations collect karte hain
        List<String> accepted = new ArrayList<>();
        if (!modelAns.trim().isEmpty()) {
            accepted.add(modelAns);
        }

        if (dalFacade != null) {
            List<AlternativeTranslation> alts = dalFacade.getTranslationsByQuestionId(qId);
            if (alts != null) {
                for (AlternativeTranslation a : alts) {
                    if (a != null && a.getAlternativeText() != null && !a.getAlternativeText().trim().isEmpty()) {
                        accepted.add(a.getAlternativeText());
                    }
                }
            }
        }

        // FR-TE-07: BleuCalculator se highest BLEU score * 100 calculate karte hain
        double score = BleuCalculator.evaluate(learnerTyped, accepted);

        // FR-RF-05: translation similarity-based evaluate hoti hai
        return new QuestionResultDTO(
                qId,
                ExerciseType.TRANSLATION,
                q.getPrompt(),
                q.getDisplayOrder(),
                learnerTyped,
                modelAns,
                score,
                QuestionStatus.SIMILARITY_BASED,
                "BLEU"
        );
    }

    // UC-11: Section 5.8 Persian-Typing Evaluation (highest normalized Levenshtein * 100)
    public QuestionResultDTO evaluatePersianTyping(Question q, LearnerResponseDTO response) {
        String qId = q.getQuestionId();
        String modelAns = (q.getModelAnswer() != null) ? q.getModelAnswer() : "";

        // check unanswered
        boolean isUnanswered = (response == null || response.getTypedAnswer() == null || response.getTypedAnswer().trim().isEmpty());
        if (isUnanswered) {
            // FR-PE-06: unanswered receives 0
            return new QuestionResultDTO(
                    qId,
                    ExerciseType.PERSIAN_TYPING,
                    q.getPrompt(),
                    q.getDisplayOrder(),
                    "",
                    modelAns,
                    0.0,
                    QuestionStatus.UNANSWERED,
                    "LEVENSHTEIN"
            );
        }

        String learnerTyped = response.getTypedAnswer();

        // accepted persian answers collect karte hain (model + alternatives)
        List<String> accepted = new ArrayList<>();
        if (!modelAns.trim().isEmpty()) {
            accepted.add(modelAns);
        }

        if (dalFacade != null) {
            List<AlternativePersianTyping> alts = dalFacade.getPersianTypingsByQuestionId(qId);
            if (alts != null) {
                for (AlternativePersianTyping a : alts) {
                    if (a != null && a.getAlternativeText() != null && !a.getAlternativeText().trim().isEmpty()) {
                        accepted.add(a.getAlternativeText());
                    }
                }
            }
        }

        // FR-PE-04: LevenshteinCalculator se highest normalized similarity * 100 calculate karte hain
        double score = LevenshteinCalculator.evaluate(learnerTyped, accepted);

        // FR-RF-05: persian-typing character-similarity-based hoti hai
        return new QuestionResultDTO(
                qId,
                ExerciseType.PERSIAN_TYPING,
                q.getPrompt(),
                q.getDisplayOrder(),
                learnerTyped,
                modelAns,
                score,
                QuestionStatus.SIMILARITY_BASED,
                "LEVENSHTEIN"
        );
    }
}
