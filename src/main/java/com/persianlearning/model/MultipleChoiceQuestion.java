package com.persianlearning.model;

import java.util.ArrayList;
import java.util.List;

public class MultipleChoiceQuestion extends Question {
    private List<McqOption> options = new ArrayList<>();

    public MultipleChoiceQuestion() {
        setExerciseType(ExerciseType.MULTIPLE_CHOICE);
    }

    public MultipleChoiceQuestion(String questionId, String chapterId, String prompt, int displayOrder) {
        super(questionId, chapterId, ExerciseType.MULTIPLE_CHOICE, prompt, displayOrder);
    }

    public List<McqOption> getOptions() {
        return options;
    }

    public void setOptions(List<McqOption> options) {
        if (options != null) {
            this.options = options;
        } else {
            this.options = new ArrayList<>();
        }
    }

    public McqOption getCorrectOption() {
        for (McqOption opt : options) {
            if (opt.isCorrect()) {
                return opt;
            }
        }
        return null;
    }
}
