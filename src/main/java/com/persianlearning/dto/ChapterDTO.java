package com.persianlearning.dto;

import java.io.Serializable;

public class ChapterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chapterId;
    private String title;
    private int version;

    public ChapterDTO() {
    }

    public ChapterDTO(String chapterId, String title) {
        this(chapterId, title, 0);
    }

    public ChapterDTO(String chapterId, String title, int version) {
        this.chapterId = chapterId;
        this.title = title;
        this.version = version;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return title;
    }
}
