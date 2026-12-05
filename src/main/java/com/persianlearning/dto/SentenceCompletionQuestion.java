package com.persianlearning.dto;

import java.util.ArrayList;
import java.util.List;

public class SentenceCompletionQuestion extends Question {
    private static final long serialVersionUID = 1L;

    private List<AlternativeCompletion> alternatives = new ArrayList<>();

    public SentenceCompletionQuestion() {
        setExerciseType(ExerciseType.SENTENCE_COMPLETION);
    }

    public SentenceCompletionQuestion(String questionId, String chapterId, String prompt, int displayOrder,
                                      String incompleteSentence, String modelCompletion) {
        super(questionId, chapterId, ExerciseType.SENTENCE_COMPLETION, prompt, displayOrder);
        setIncompleteSentence(incompleteSentence);
        setModelAnswer(modelCompletion);
    }

    public String getModelCompletion() {
        return getModelAnswer();
    }

    public void setModelCompletion(String modelCompletion) {
        setModelAnswer(modelCompletion);
    }

    public List<AlternativeCompletion> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<AlternativeCompletion> alternatives) {
        if (alternatives != null) {
            this.alternatives = alternatives;
        } else {
            this.alternatives = new ArrayList<>();
        }
    }
}
