package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.ExerciseType;

public interface IExerciseConfigDAO {
    List<ExerciseType> getConfiguredTypes(String chapterId);
    boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types);
    boolean deleteConfigByChapterId(String chapterId);
}
