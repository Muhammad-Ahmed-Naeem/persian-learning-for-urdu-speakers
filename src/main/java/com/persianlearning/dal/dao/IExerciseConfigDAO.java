package com.persianlearning.dal.dao;

import com.persianlearning.model.ExerciseType;
import java.util.List;

public interface IExerciseConfigDAO {
    List<ExerciseType> getConfiguredTypes(String chapterId);
    boolean saveConfiguredTypes(String chapterId, List<ExerciseType> types);
    boolean deleteConfigByChapterId(String chapterId);
}
