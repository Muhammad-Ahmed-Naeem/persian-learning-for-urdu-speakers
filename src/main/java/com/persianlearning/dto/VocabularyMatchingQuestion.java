package com.persianlearning.dto;

import java.util.ArrayList;
import java.util.List;

public class VocabularyMatchingQuestion extends Question {
    private static final long serialVersionUID = 1L;

    private List<MatchingPair> pairs = new ArrayList<>();

    public VocabularyMatchingQuestion() {
        setExerciseType(ExerciseType.VOCABULARY_MATCHING);
    }

    public VocabularyMatchingQuestion(String questionId, String chapterId, String prompt, int displayOrder) {
        super(questionId, chapterId, ExerciseType.VOCABULARY_MATCHING, prompt, displayOrder);
    }

    public List<MatchingPair> getPairs() {
        return pairs;
    }

    public void setPairs(List<MatchingPair> pairs) {
        if (pairs != null) {
            this.pairs = pairs;
        } else {
            this.pairs = new ArrayList<>();
        }
    }
}
