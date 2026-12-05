package com.persianlearning.dto;

import java.io.Serializable;

public class MatchingPairDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String pairId;
    private String leftItem;
    private String rightItem;
    private int orderIndex;

    public MatchingPairDTO() {
    }

    public MatchingPairDTO(String pairId, String leftItem, String rightItem, int orderIndex) {
        this.pairId = pairId;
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

    @Override
    public String toString() {
        return leftItem + " <-> " + rightItem;
    }
}
