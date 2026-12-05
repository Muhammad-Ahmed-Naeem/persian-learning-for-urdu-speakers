package com.persianlearning.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseQuestionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String questionId;
    private String chapterId;
    private ExerciseType exerciseType;
    private String prompt;
    private int displayOrder;

    private String incompleteSentence;
    private String sourceText;
    private ArrayList<McqChoiceDTO> mcqChoices = new ArrayList<>();
    private ArrayList<String> matchingLeftItems = new ArrayList<>();
    private ArrayList<String> matchingRightChoices = new ArrayList<>();

    public ExerciseQuestionDTO() {
    }

    public ExerciseQuestionDTO(String questionId, String chapterId, ExerciseType exerciseType,
                               String prompt, int displayOrder) {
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

    public String getSourceText() {
        return sourceText;
    }

    public void setSourceText(String sourceText) {
        this.sourceText = sourceText;
    }

    public List<McqChoiceDTO> getMcqChoices() {
        return Collections.unmodifiableList(mcqChoices);
    }

    public void setMcqChoices(List<McqChoiceDTO> mcqChoices) {
        this.mcqChoices = (mcqChoices != null) ? new ArrayList<>(mcqChoices) : new ArrayList<McqChoiceDTO>();
    }

    public List<String> getMatchingLeftItems() {
        return Collections.unmodifiableList(matchingLeftItems);
    }

    public void setMatchingLeftItems(List<String> matchingLeftItems) {
        this.matchingLeftItems = (matchingLeftItems != null) ? new ArrayList<>(matchingLeftItems) : new ArrayList<String>();
    }

    public List<String> getMatchingRightChoices() {
        return Collections.unmodifiableList(matchingRightChoices);
    }

    public void setMatchingRightChoices(List<String> matchingRightChoices) {
        this.matchingRightChoices = (matchingRightChoices != null) ? new ArrayList<>(matchingRightChoices) : new ArrayList<String>();
    }

    @Override
    public String toString() {
        return "ExerciseQuestionDTO{"
                + "questionId='" + questionId + '\''
                + ", exerciseType=" + exerciseType
                + ", displayOrder=" + displayOrder
                + '}';
    }
}
