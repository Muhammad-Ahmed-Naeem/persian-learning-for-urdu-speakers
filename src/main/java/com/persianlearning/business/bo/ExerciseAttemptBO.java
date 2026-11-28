package com.persianlearning.business.bo;

import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.Question;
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
        this.dalFacade = dalFacade;
        this.evaluationBO = evaluationBO;
    }

    // UC-11: FR-EA-01, FR-EA-02, BR-06 start new attempt for chapter questions
    public ActiveAttemptDTO startAttempt(String chapterId) {
        // TODO: UC-11 verify chapter exists and has configured questions (BR-06)
        // Filter questions by chapter configured exercise types
        // Sort questions in administrator configured display order
        // Initialize ActiveAttemptDTO and notifyObservers
        return null;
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
        // TODO: UC-11 store response in active attempt and notifyObservers
    }

    // UC-11: get learner response for question
    public LearnerResponseDTO getResponse(String questionId) {
        // TODO: UC-11 return response from active attempt
        return null;
    }

    // UC-11: FR-EA-09 identify unanswered questions before confirmation
    public List<String> getUnansweredQuestionIds() {
        // TODO: UC-11 find unanswered questions in active attempt
        return Collections.emptyList();
    }

    public boolean hasUnansweredQuestions() {
        // TODO: UC-11 check if any questions in active attempt remain unanswered
        return false;
    }

    // UC-11: FR-EA-08 request submission confirmation
    public void requestSubmission() {
        // TODO: UC-11 mark active attempt as pending confirmation
    }

    // UC-11: FR-EA-10, BR-14 cancel submission and preserve responses in active attempt
    public void cancelSubmission() {
        // TODO: UC-11 cancel confirmation state without losing entered responses
    }

    // UC-11: FR-EA-07, FR-EA-12, FR-EA-13 confirm and submit attempt to evaluationBO
    public ExerciseResultDTO confirmAndSubmit() {
        // TODO: UC-11 invoke evaluationBO.evaluateAttempt
        // Store latestResult for UC-12
        // Clear active attempt session and notifyObservers
        return null;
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
