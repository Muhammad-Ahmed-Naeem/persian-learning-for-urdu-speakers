package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.exception.EvaluationException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;
import com.persianlearning.server.SubmissionValidator;
import com.persianlearning.server.mapper.ServerExercisePresentationMapper;
import com.persianlearning.server.mapper.ServerSubmissionMapper;

// UC-11 BO: Attempt a Chapter Exercise
// Responsible for managing active exercise session response preservation and submission confirmation
public class ExerciseAttemptBO extends Observable {

    private final IDALFacade dalFacade;
    private final EvaluationBO evaluationBO;

    private ActiveAttemptDTO activeAttempt;
    private List<Question> cachedQuestions;
    private ExerciseResultDTO latestResult;

    public ExerciseAttemptBO(IDALFacade dalFacade, EvaluationBO evaluationBO) {
        // dalFacade aur evaluationBO dependencies inject hoti hain
        this.dalFacade = dalFacade;
        this.evaluationBO = evaluationBO;
    }

    // UC-11: FR-EA-01, FR-EA-02, BR-06 start new attempt for chapter questions
    public ActiveAttemptDTO startAttempt(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId", "Chapter ID cannot be blank.");
        }

        String trimmedChId = chapterId.trim();

        // 1. check parent chapter exists in database (BR-01, BR-06)
        Chapter ch = (dalFacade != null) ? dalFacade.getChapterById(trimmedChId) : null;
        if (ch == null) {
            throw new ChapterNotFoundException("chapterId", "Selected chapter does not exist.");
        }

        String chapterTitle = ch.getTitle();

        List<Question> configuredQuestions = dalFacade.loadConfiguredQuestionsForAttempt(trimmedChId);
        List<Question> filtered = new ArrayList<>();
        for (Question question : configuredQuestions) {
            if (question != null && question.getExerciseType() != null
                    && trimmedChId.equals(question.getChapterId())) {
                filtered.add(question);
            }
        }

        // BR-06: An exercise shall not begin unless its chapter contains at least one valid configured question
        if (filtered.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "Chapter has no configured questions to attempt.");
        }

        // FR-EA-02: administrator-configured display order mein sort karte hain
        filtered.sort(Comparator.comparingInt(Question::getDisplayOrder));

        // ActiveAttemptDTO create karte hain with QuestionDTOs
        List<QuestionDTO> dtoList = new ArrayList<>();
        for (Question q : filtered) {
            QuestionDTO dto = new QuestionDTO(
                    q.getQuestionId(),
                    q.getChapterId(),
                    q.getExerciseType(),
                    q.getPrompt(),
                    q.getDisplayOrder()
            );
            dto.setSourceText(q.getSourceText());
            dto.setModelAnswer(q.getModelAnswer());
            dto.setIncompleteSentence(q.getIncompleteSentence());
            dtoList.add(dto);
        }

        this.activeAttempt = new ActiveAttemptDTO(trimmedChId, chapterTitle, dtoList);
        this.cachedQuestions = filtered;
        this.latestResult = null;

        // UI observers ko notify karte hain attempt start hone par
        notifyObservers();
        return this.activeAttempt;
    }

    // UC-11: return currently active exercise session
    public ActiveAttemptDTO getActiveAttempt() {
        return activeAttempt;
    }

    // UC-11: return configured questions for active attempt
    public List<Question> getActiveQuestions() {
        if (cachedQuestions != null) {
            return cachedQuestions;
        }
        return Collections.emptyList();
    }

    // UC-11: FR-EA-06 record response and preserve state when moving among questions
    public void recordResponse(String questionId, LearnerResponseDTO response) {
        if (activeAttempt != null && questionId != null && response != null) {
            // response ko activeAttempt map mein store karte hain (answers preserve rehte hain)
            activeAttempt.setResponse(questionId, response);
            notifyObservers();
        }
    }

    // UC-11: get learner response for question
    public LearnerResponseDTO getResponse(String questionId) {
        if (activeAttempt != null && questionId != null) {
            return activeAttempt.getResponse(questionId);
        }
        return null;
    }

    // UC-11: FR-EA-09 identify unanswered questions before confirmation
    public List<String> getUnansweredQuestionIds() {
        if (activeAttempt != null) {
            return activeAttempt.getUnansweredQuestionIds();
        }
        return Collections.emptyList();
    }

    public boolean hasUnansweredQuestions() {
        if (activeAttempt != null) {
            return activeAttempt.hasUnansweredQuestions();
        }
        return false;
    }

    // UC-11: FR-EA-08 request submission confirmation
    public void requestSubmission() {
        if (activeAttempt != null) {
            // submission confirmation state set karte hain
            activeAttempt.setSubmissionConfirmed(true);
            notifyObservers();
        }
    }

    // UC-11: FR-EA-10, BR-14 cancel submission and preserve responses in active attempt
    public void cancelSubmission() {
        if (activeAttempt != null) {
            // cancel submission resets confirmation state without discarding active responses
            activeAttempt.setSubmissionConfirmed(false);
            notifyObservers();
        }
    }

    // UC-11: FR-EA-07, FR-EA-12, FR-EA-13 confirm and submit attempt to evaluationBO
    public ExerciseResultDTO confirmAndSubmit() {
        if (activeAttempt == null) {
            throw new EmptyAttemptException("attempt", "No active attempt session to submit.");
        }

        if (evaluationBO == null) {
            throw new EvaluationException("evaluationBO is not available for evaluation.");
        }

        ExerciseResultDTO result;
        try {
            // evaluationBO engine call karte hain passing attempt and questions
            result = evaluationBO.evaluateAttempt(
                    activeAttempt,
                    cachedQuestions,
                    activeAttempt.getChapterTitle()
            );
        } catch (RuntimeException failure) {
            throw new EvaluationException(failure);
        }

        if (result == null) {
            throw new EvaluationException("Evaluation returned no result.");
        }
        this.latestResult = result;
        this.activeAttempt = null;
        this.cachedQuestions = null;
        notifyObservers();
        return result;
    }

    // WP-02: Stateless, thread-safe exercise presentation builder (strips model answers & correctness flags)
    public ExercisePresentationDTO getExercisePresentation(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId", "Chapter ID cannot be blank.");
        }
        String trimmedChId = chapterId.trim();
        Chapter ch = (dalFacade != null) ? dalFacade.getChapterById(trimmedChId) : null;
        if (ch == null) {
            throw new ChapterNotFoundException("chapterId", "Selected chapter does not exist.");
        }

        List<Question> configuredQuestions = (dalFacade != null)
                ? dalFacade.loadConfiguredQuestionsForAttempt(trimmedChId)
                : Collections.<Question>emptyList();
        List<Question> filtered = filterAndSortQuestions(trimmedChId, configuredQuestions);
        if (filtered.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "Chapter has no configured questions to attempt.");
        }

        return new ServerExercisePresentationMapper(dalFacade)
                .toPresentation(trimmedChId, ch.getTitle(), filtered);
    }

    // WP-02: Stateless, thread-safe authoritative submission validation & evaluation (AR-DB-02, AR-CC-05)
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) {
        String chapterId = (submission != null && submission.getChapterId() != null)
                ? submission.getChapterId().trim()
                : "";
        Chapter ch = (!chapterId.isEmpty() && dalFacade != null)
                ? dalFacade.getChapterById(chapterId)
                : null;
        List<Question> configuredQuestions = (ch != null && dalFacade != null)
                ? dalFacade.loadConfiguredQuestionsForAttempt(chapterId)
                : Collections.<Question>emptyList();
        List<Question> filtered = filterAndSortQuestions(chapterId, configuredQuestions);

        SubmissionValidator.validate(submission, ch != null, filtered);

        if (evaluationBO == null) {
            throw new EvaluationException("evaluationBO is not available for evaluation.");
        }

        ActiveAttemptDTO mappedAttempt = new ServerSubmissionMapper().fromSubmission(submission);
        ExerciseResultDTO result;
        try {
            result = evaluationBO.evaluateAttempt(mappedAttempt, filtered, ch.getTitle());
        } catch (RuntimeException failure) {
            throw new EvaluationException(failure);
        }

        if (result == null) {
            throw new EvaluationException("Evaluation returned no result.");
        }
        return result;
    }

    private List<Question> filterAndSortQuestions(String chapterId, List<Question> configuredQuestions) {
        List<Question> filtered = new ArrayList<>();
        if (configuredQuestions != null) {
            for (Question question : configuredQuestions) {
                if (question != null && question.getExerciseType() != null
                        && chapterId.equals(question.getChapterId())) {
                    filtered.add(question);
                }
            }
        }
        filtered.sort(Comparator.comparingInt(Question::getDisplayOrder));
        return filtered;
    }

    // UC-12 getter for latest evaluation result
    public ExerciseResultDTO getLatestResult() {
        return latestResult;
    }

    public void clearResult() {
        this.latestResult = null;
        notifyObservers();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
