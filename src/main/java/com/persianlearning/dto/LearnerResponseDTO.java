package com.persianlearning.dto;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

// dto holding learner response during active exercise attempt
public class LearnerResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String questionId;
    private ExerciseType exerciseType;

    // for mcq
    private String selectedOptionId;

    // for vocabulary matching: left item to right item mapping
    private Map<String, String> matchingPairs = new HashMap<>();

    // for text answers (sentence completion, translation, persian typing)
    private String typedAnswer;

    public LearnerResponseDTO() {
    }

    public LearnerResponseDTO(String questionId, ExerciseType exerciseType) {
        this.questionId = questionId;
        this.exerciseType = exerciseType;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public void setExerciseType(ExerciseType exerciseType) {
        this.exerciseType = exerciseType;
    }

    public String getSelectedOptionId() {
        return selectedOptionId;
    }

    public void setSelectedOptionId(String selectedOptionId) {
        this.selectedOptionId = selectedOptionId;
    }

    public Map<String, String> getMatchingPairs() {
        return matchingPairs;
    }

    public void setMatchingPairs(Map<String, String> matchingPairs) {
        if (matchingPairs != null) {
            this.matchingPairs = matchingPairs;
        } else {
            this.matchingPairs = new HashMap<>();
        }
    }

    public String getTypedAnswer() {
        return typedAnswer;
    }

    public void setTypedAnswer(String typedAnswer) {
        this.typedAnswer = typedAnswer;
    }

    // checks if question has been answered by student
    public boolean isAnswered() {
        if (exerciseType == ExerciseType.MULTIPLE_CHOICE) {
            if (selectedOptionId != null && !selectedOptionId.trim().isEmpty()) {
                return true;
            }
            return false;
        }

        if (exerciseType == ExerciseType.VOCABULARY_MATCHING) {
            if (matchingPairs != null && !matchingPairs.isEmpty()) {
                return true;
            }
            return false;
        }

        // text based questions
        if (typedAnswer != null && !typedAnswer.trim().isEmpty()) {
            return true;
        }
        return false;
    }
}
