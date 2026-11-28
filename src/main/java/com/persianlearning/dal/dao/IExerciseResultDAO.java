package com.persianlearning.dal.dao;

import com.persianlearning.dto.ExerciseResultDTO;

// UC-12 DAO interface: Exercise Result and Corrective Feedback Access
public interface IExerciseResultDAO {
    void saveResultSummary(ExerciseResultDTO result);
    ExerciseResultDTO getLatestResultByChapter(String chapterId);
    String getModelAnswerExplanation(String questionId);
}
