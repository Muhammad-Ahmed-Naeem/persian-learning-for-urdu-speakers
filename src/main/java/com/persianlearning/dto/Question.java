package com.persianlearning.dto;

import java.io.Serializable;

public class Question implements Serializable {
    private static final long serialVersionUID = 1L;

    private String questionId;
    private String chapterId;
    private ExerciseType exerciseType;
    private String prompt;
    private int displayOrder;

    // Optional fields for specialized question types
    private String incompleteSentence;
    private String modelAnswer;
    private String sourceText;

    public Question() {
    }

    public Question(String questionId, String chapterId, ExerciseType exerciseType, String prompt, int displayOrder) {
        this.questionId = questionId;
        this.chapterId = chapterId;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.displayOrder = displayOrder;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public void setExerciseType(ExerciseType exerciseType) {
        this.exerciseType = exerciseType;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getIncompleteSentence() {
        return incompleteSentence;
    }

    public void setIncompleteSentence(String incompleteSentence) {
        this.incompleteSentence = incompleteSentence;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public void setModelAnswer(String modelAnswer) {
        this.modelAnswer = modelAnswer;
    }

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }
}
