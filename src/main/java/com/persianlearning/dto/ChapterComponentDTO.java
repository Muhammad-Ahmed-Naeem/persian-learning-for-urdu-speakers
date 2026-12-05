package com.persianlearning.dto;

import java.io.Serializable;

public class ChapterComponentDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String componentId;
    private String chapterId;
    private ComponentType type;
    private int orderIndex;
    private String content;
    private int version;

    public ChapterComponentDTO() {
    }

    public ChapterComponentDTO(String componentId, String chapterId, ComponentType type, int orderIndex, String content) {
        this(componentId, chapterId, type, orderIndex, content, 0);
    }

    public ChapterComponentDTO(String componentId, String chapterId, ComponentType type, int orderIndex, String content, int version) {
        this.componentId = componentId;
        this.chapterId = chapterId;
        this.type = type;
        this.orderIndex = orderIndex;
        this.content = content;
        this.version = version;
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

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
