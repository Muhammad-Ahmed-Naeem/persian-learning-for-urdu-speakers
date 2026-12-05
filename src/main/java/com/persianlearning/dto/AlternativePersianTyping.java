package com.persianlearning.dto;

import java.io.Serializable;

// model for persian typing alternative accepted answer
public class AlternativePersianTyping implements Serializable {
    private static final long serialVersionUID = 1L;

    private String altId;
    private String questionId;
    private String alternativeText;
    private int orderIndex;

    public AlternativePersianTyping() {
    }

    public AlternativePersianTyping(String altId, String questionId, String alternativeText, int orderIndex) {
        this.altId = altId;
        this.questionId = questionId;
        this.alternativeText = alternativeText;
        this.orderIndex = orderIndex;
    }

    public String getAltId() {
        return altId;
    }

    public void setAltId(String altId) {
        this.altId = altId;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public String getAlternativeText() {
        return alternativeText;
    }

    public void setAlternativeText(String alternativeText) {
        this.alternativeText = alternativeText;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
