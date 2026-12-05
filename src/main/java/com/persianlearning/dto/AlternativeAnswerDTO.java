package com.persianlearning.dto;

import java.io.Serializable;

public class AlternativeAnswerDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String altId;
    private String alternativeText;
    private int orderIndex;

    public AlternativeAnswerDTO() {
    }

    public AlternativeAnswerDTO(String altId, String alternativeText, int orderIndex) {
        this.altId = altId;
        this.alternativeText = alternativeText;
        this.orderIndex = orderIndex;
    }

    public String getAltId() {
        return altId;
    }

    public void setAltId(String altId) {
        this.altId = altId;
    }

    public String getAlternativeText() {
        return alternativeText;
    }

    public String getAnswerText() {
        return alternativeText;
    }

    public void setAlternativeText(String alternativeText) {
        this.alternativeText = alternativeText;
    }

    public void setAnswerText(String answerText) {
        this.alternativeText = answerText;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    @Override
    public String toString() {
        return alternativeText;
    }
}
