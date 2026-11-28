package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IExerciseResultDAO;
import com.persianlearning.dto.ExerciseResultDTO;

// UC-12 DAO: Exercise Result and Corrective Feedback Access
public class ExerciseResultMySQLDAO implements IExerciseResultDAO {

    @Override
    public void saveResultSummary(ExerciseResultDTO result) {
        // TODO: UC-12 implement saving result summary for feedback history
    }

    @Override
    public ExerciseResultDTO getLatestResultByChapter(String chapterId) {
        // TODO: UC-12 implement query to retrieve latest result summary
        return null;
    }

    @Override
    public String getModelAnswerExplanation(String questionId) {
        // TODO: UC-12 implement query to retrieve model answer and explanation details
        return "";
    }
}
