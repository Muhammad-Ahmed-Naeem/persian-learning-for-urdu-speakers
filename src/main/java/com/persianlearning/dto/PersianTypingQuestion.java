package com.persianlearning.dto;

import java.util.ArrayList;
import java.util.List;

// question domain class for persian typing authoring uc09
public class PersianTypingQuestion extends Question {
    private static final long serialVersionUID = 1L;

    private List<AlternativePersianTyping> alternatives = new ArrayList<>();

    public PersianTypingQuestion() {
        setExerciseType(ExerciseType.PERSIAN_TYPING);
    }

    public PersianTypingQuestion(String questionId, String chapterId, String prompt, int displayOrder,
                                 String modelAnswer) {
        super(questionId, chapterId, ExerciseType.PERSIAN_TYPING, prompt, displayOrder);
        setModelAnswer(modelAnswer);
    }

    public List<AlternativePersianTyping> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<AlternativePersianTyping> alternatives) {
        if (alternatives != null) {
            this.alternatives = alternatives;
        } else {
            this.alternatives = new ArrayList<>();
        }
    }
}
