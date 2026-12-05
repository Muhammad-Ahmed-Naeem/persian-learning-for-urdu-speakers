package com.persianlearning.dto;

import java.util.ArrayList;
import java.util.List;

public class TranslationQuestion extends Question {
    private static final long serialVersionUID = 1L;

    private List<AlternativeTranslation> alternatives = new ArrayList<>();

    public TranslationQuestion() {
        setExerciseType(ExerciseType.TRANSLATION);
    }

    public TranslationQuestion(String questionId, String chapterId, String prompt, int displayOrder,
                               String sourceText, String modelTranslation) {
        super(questionId, chapterId, ExerciseType.TRANSLATION, prompt, displayOrder);
        setSourceText(sourceText);
        setModelAnswer(modelTranslation);
    }

    public String getModelTranslation() {
        return getModelAnswer();
    }

    public void setModelTranslation(String modelTranslation) {
        setModelAnswer(modelTranslation);
    }

    public List<AlternativeTranslation> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<AlternativeTranslation> alternatives) {
        if (alternatives != null) {
            this.alternatives = alternatives;
        } else {
            this.alternatives = new ArrayList<>();
        }
    }
}
