package com.persianlearning.dto;

import java.util.List;

import com.persianlearning.dto.ExerciseType;

public class QuestionDTO {
    private String questionId;
    private String chapterId;
    private ExerciseType exerciseType;
    private String prompt;
    private int displayOrder;

    private String incompleteSentence;
    private String modelAnswer;
    private String sourceText;

    private List<McqOptionDTO> options;
    private List<MatchingPairDTO> pairs;
    private List<AlternativeAnswerDTO> alternativeCompletions;
    private List<AlternativeAnswerDTO> alternativeTranslations;
    private List<AlternativeAnswerDTO> alternativePersianTypings;

    public QuestionDTO() {
    }

    public QuestionDTO(String questionId, String chapterId, ExerciseType exerciseType, String prompt, int displayOrder) {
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

    public int getOrderNum() {
        return displayOrder;
    }

    public void setOrderNum(int orderNum) {
        this.displayOrder = orderNum;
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

    public List<McqOptionDTO> getOptions() {
        return options;
    }

    public void setOptions(List<McqOptionDTO> options) {
        this.options = options;
    }

    public List<MatchingPairDTO> getPairs() {
        return pairs;
    }

    public void setPairs(List<MatchingPairDTO> pairs) {
        this.pairs = pairs;
    }

    public List<AlternativeAnswerDTO> getAlternativeCompletions() {
        return alternativeCompletions;
    }

    public void setAlternativeCompletions(List<AlternativeAnswerDTO> alternativeCompletions) {
        this.alternativeCompletions = alternativeCompletions;
    }

    public List<AlternativeAnswerDTO> getAlternativeTranslations() {
        return alternativeTranslations;
    }

    public void setAlternativeTranslations(List<AlternativeAnswerDTO> alternativeTranslations) {
        this.alternativeTranslations = alternativeTranslations;
    }

    public List<AlternativeAnswerDTO> getAlternativePersianTypings() {
        return alternativePersianTypings;
    }

    public void setAlternativePersianTypings(List<AlternativeAnswerDTO> alternativePersianTypings) {
        this.alternativePersianTypings = alternativePersianTypings;
    }

    @Override
    public String toString() {
        return "QuestionDTO{" +
                "questionId='" + questionId + '\'' +
                ", exerciseType=" + exerciseType +
                ", prompt='" + prompt + '\'' +
                ", displayOrder=" + displayOrder +
                '}';
    }
}
