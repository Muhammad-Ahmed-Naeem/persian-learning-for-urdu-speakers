package com.persianlearning.dto;

public class ChapterDTO {

    private String chapterId;
    private String title;

    public ChapterDTO() {
    }

    public ChapterDTO(String chapterId, String title) {
        this.chapterId = chapterId;
        this.title = title;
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

    @Override
    public String toString() {
        return title;
    }
}
