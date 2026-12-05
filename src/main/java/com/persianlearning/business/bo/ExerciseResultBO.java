package com.persianlearning.business.bo;

import com.persianlearning.contract.mapper.ExerciseFeedbackMapper;
import java.util.List;

import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// UC-12 BO: View Results and Corrective Feedback
// Responsible for checking a completed result and preparing the text the result screen shows
public class ExerciseResultBO extends Observable {

    private final ExerciseFeedbackMapper feedback = new ExerciseFeedbackMapper();
    private ExerciseResultDTO currentResult;

    // UC-12: receive completed evaluation result from UC-11 and notify observers
    public void setResult(ExerciseResultDTO result) {
        feedback.requireDisplayable(result);
        this.currentResult = result;
        notifyObservers();
    }

    // UC-12: retrieve active or latest evaluation result
    public ExerciseResultDTO getLatestResult() {
        return currentResult;
    }

    public String getFormattedSummary(ExerciseResultDTO result) {
        return feedback.getFormattedSummary(result);
    }

    public static String formatDisplayScore(double score) {
        return ExerciseFeedbackMapper.formatDisplayScore(score);
    }

    public List<String[]> buildFeedbackRows(ExerciseResultDTO result) {
        return feedback.mapResult(result);
    }

    // UC-12: FR-RF-07 clear active result and prepare for return to chapter
    public void clearResult() {
        this.currentResult = null;
        notifyObservers();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
