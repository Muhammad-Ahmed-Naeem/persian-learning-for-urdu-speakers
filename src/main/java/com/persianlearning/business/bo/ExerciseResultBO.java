package com.persianlearning.business.bo;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// UC-12 BO: View Results and Corrective Feedback
// Responsible for processing, formatting, and presenting evaluation results and corrective feedback
public class ExerciseResultBO extends Observable {

    private final IDALFacade dalFacade;
    private ExerciseResultDTO currentResult;

    public ExerciseResultBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    // UC-12: receive completed evaluation result from UC-11 and notify observers
    public void setResult(ExerciseResultDTO result) {
        // TODO: UC-12 store result and notifyObservers
        this.currentResult = result;
        notifyObservers();
    }

    // UC-12: retrieve active or latest evaluation result
    public ExerciseResultDTO getLatestResult() {
        return currentResult;
    }

    // UC-12: FR-RF-01 to FR-RF-06 compute formatted summary statistics for display
    public String getFormattedSummary(ExerciseResultDTO result) {
        // TODO: UC-12 calculate total questions, answered, unanswered, and formatted mean percentage score
        return "";
    }

    // UC-12: FR-RF-07 clear active result and prepare for return to chapter
    public void clearResult() {
        // TODO: UC-12 reset currentResult and notifyObservers
        this.currentResult = null;
        notifyObservers();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
