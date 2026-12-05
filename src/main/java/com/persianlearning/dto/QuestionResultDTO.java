package com.persianlearning.dto;

import java.io.Serializable;

// per question evaluation result and corrective feedback dto
public class QuestionResultDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String questionId;
    private ExerciseType exerciseType;
    private String prompt;
    private int displayOrder;

    private String learnerAnswer;
    private String modelAnswer;

    private double score;
    private QuestionStatus status;
    private String similarityType; // "BLEU" or "LEVENSHTEIN" or null for objective

    public QuestionResultDTO() {
    }

    public QuestionResultDTO(String questionId, ExerciseType exerciseType, String prompt, int displayOrder,
                             String learnerAnswer, String modelAnswer, double score, QuestionStatus status,
                             String similarityType) {
        this.questionId = questionId;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.displayOrder = displayOrder;
        this.learnerAnswer = learnerAnswer;
        this.modelAnswer = modelAnswer;
        this.score = score;
        this.status = status;
        this.similarityType = similarityType;
    }

    public QuestionResultDTO(String questionId, ExerciseType exerciseType, String prompt,
                             String learnerAnswer, String modelAnswer, double score,
                             QuestionStatus status, double similarityScore, String similarityType,
                             int displayOrder) {
        this(questionId, exerciseType, prompt, displayOrder, learnerAnswer, modelAnswer, score, status, similarityType);
    }

    public double getSimilarityScore() {
        return this.score;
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

    public String getLearnerAnswer() {
        return learnerAnswer;
    }

    public void setLearnerAnswer(String learnerAnswer) {
        this.learnerAnswer = learnerAnswer;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public void setModelAnswer(String modelAnswer) {
        this.modelAnswer = modelAnswer;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public QuestionStatus getStatus() {
        return status;
    }

    public void setStatus(QuestionStatus status) {
        this.status = status;
    }

    public String getSimilarityType() {
        return similarityType;
    }

    public void setSimilarityType(String similarityType) {
        this.similarityType = similarityType;
    }

    // helper to display rounded score in ui
    public int getRoundedScore() {
        return (int) Math.round(score);
    }
}
