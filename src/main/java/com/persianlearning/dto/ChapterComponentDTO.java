package com.persianlearning.dto;

import com.persianlearning.model.ComponentType;

public class ChapterComponentDTO {

    private String componentId;
    private String chapterId;
    private ComponentType type;
    private int orderIndex;
    private String content;

    public ChapterComponentDTO() {
    }

    public ChapterComponentDTO(String componentId, String chapterId, ComponentType type, int orderIndex, String content) {
        this.componentId = componentId;
        this.chapterId = chapterId;
        this.type = type;
        this.orderIndex = orderIndex;
        this.content = content;
    }

    public String getComponentId() {
        return componentId;
    }

    public void setComponentId(String componentId) {
        this.componentId = componentId;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public ComponentType getType() {
        return type;
    }

    public void setType(ComponentType type) {
        this.type = type;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
