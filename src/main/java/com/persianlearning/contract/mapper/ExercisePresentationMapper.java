package com.persianlearning.contract.mapper;

import java.util.List;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;

// WP-02: implement this on the server when building learner exercises.
// Make sure model answers, isCorrect flags, and alternatives are stripped, and matching right-hand choices are shuffled.
public interface ExercisePresentationMapper<QuestionModel> {

    ExerciseQuestionDTO toPresentationQuestion(QuestionModel question);

    ExercisePresentationDTO toPresentation(String chapterId, String chapterTitle, List<QuestionModel> questions);
}
