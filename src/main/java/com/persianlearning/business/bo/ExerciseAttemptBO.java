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
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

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

        // 2. chapter ke configured questions load karte hain
        List<Question> allQuestions = (dalFacade != null) ? dalFacade.getQuestionsByChapterId(trimmedChId) : Collections.emptyList();
        if (allQuestions == null) {
            allQuestions = Collections.emptyList();
        }

        // 3. filter by configured exercise types (FR-EA-01)
        List<ExerciseType> configuredTypes = (dalFacade != null) ? dalFacade.getConfiguredTypes(trimmedChId) : Collections.emptyList();
        List<Question> filtered = new ArrayList<>();
        for (Question q : allQuestions) {
            if (q != null) {
                // agar types configure hue hain to match karte hain, warna default include
                if (configuredTypes == null || configuredTypes.isEmpty() || configuredTypes.contains(q.getExerciseType())) {
                    filtered.add(q);
                }
            }
        }

        // BR-06: An exercise shall not begin unless its chapter contains at least one valid configured question
        if (filtered.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "Chapter has no configured questions to attempt.");
        }

        // FR-EA-02: administrator-configured display order mein sort karte hain
        filtered.sort(Comparator.comparingInt(Question::getDisplayOrder));
        this.cachedQuestions = new ArrayList<>(filtered);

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

        try {
            // evaluationBO engine call karte hain passing attempt and questions
            ExerciseResultDTO result = evaluationBO.evaluateAttempt(
                    activeAttempt,
                    cachedQuestions,
                    activeAttempt.getChapterTitle()
            );

            // store result for UC-12
            this.latestResult = result;

            // active attempt clear karte hain post-submission
            this.activeAttempt = null;
            this.cachedQuestions = null;

            notifyObservers();
            return result;
        } catch (Exception e) {
            // BR-16: failed evaluation displays error and does not present partial result
            throw new EvaluationException("Evaluation failed: " + e.getMessage());
        }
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
