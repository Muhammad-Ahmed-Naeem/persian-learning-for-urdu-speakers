package com.persianlearning.dto;

import java.io.Serializable;

public class McqOptionDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String optionId;
    private String optionText;
    private boolean isCorrect;
    private int orderIndex;

    public McqOptionDTO() {
    }

    public McqOptionDTO(String optionId, String optionText, boolean isCorrect, int orderIndex) {
        this.optionId = optionId;
        this.optionText = optionText;
        this.isCorrect = isCorrect;
        this.orderIndex = orderIndex;
    }

    public String getOptionId() {
        return optionId;
    }

    public void setOptionId(String optionId) {
        this.optionId = optionId;
    }

    public String getOptionText() {
        return optionText;
    }

    public void setOptionText(String optionText) {
        this.optionText = optionText;
    }

    public boolean isCorrect() {
        return isCorrect;
    }

    public void setCorrect(boolean correct) {
        isCorrect = correct;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    @Override
    public String toString() {
        if (isCorrect) {
            return optionText + " (Correct)";
        }
        return optionText;
    }
}
