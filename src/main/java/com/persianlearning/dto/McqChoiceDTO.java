package com.persianlearning.dto;

import java.io.Serializable;

public class McqChoiceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String optionId;
    private String optionText;
    private int orderIndex;

    public McqChoiceDTO() {
    }

    public McqChoiceDTO(String optionId, String optionText, int orderIndex) {
        this.optionId = optionId;
        this.optionText = optionText;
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

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    @Override
    public String toString() {
        return optionText != null ? optionText : "";
    }
}
