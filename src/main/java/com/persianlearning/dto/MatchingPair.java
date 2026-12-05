package com.persianlearning.dto;

import java.io.Serializable;

public class MatchingPair implements Serializable {
    private static final long serialVersionUID = 1L;

    private String pairId;
    private String questionId;
    private String leftItem;
    private String rightItem;
    private int orderIndex;
    private String glossaryEntryId;

    public MatchingPair() {
    }

    public MatchingPair(String pairId, String questionId, String leftItem, String rightItem, int orderIndex) {
        this.pairId = pairId;
        this.questionId = questionId;
        this.leftItem = leftItem;
        this.rightItem = rightItem;
        this.orderIndex = orderIndex;
    }

    public String getPairId() {
        return pairId;
    }

    public void setPairId(String pairId) {
        this.pairId = pairId;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public String getLeftItem() {
        return leftItem;
    }

    public void setLeftItem(String leftItem) {
        this.leftItem = leftItem;
    }

    public String getRightItem() {
        return rightItem;
    }

    public void setRightItem(String rightItem) {
        this.rightItem = rightItem;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public String getGlossaryEntryId() {
        return glossaryEntryId;
    }

    public void setGlossaryEntryId(String glossaryEntryId) {
        this.glossaryEntryId = glossaryEntryId;
    }
}
