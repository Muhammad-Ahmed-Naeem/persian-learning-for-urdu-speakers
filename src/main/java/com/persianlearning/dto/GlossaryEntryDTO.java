package com.persianlearning.dto;

public class GlossaryEntryDTO {

    private String entryId;
    private String chapterId;
    private String persianWord;
    private String urduMeaning;

    public GlossaryEntryDTO() {
    }

    public GlossaryEntryDTO(String entryId, String chapterId, String persianWord, String urduMeaning) {
        this.entryId = entryId;
        this.chapterId = chapterId;
        this.persianWord = persianWord;
        this.urduMeaning = urduMeaning;
    }

    public String getEntryId() {
        return entryId;
    }

    public void setEntryId(String entryId) {
        this.entryId = entryId;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public String getPersianWord() {
        return persianWord;
    }

    public void setPersianWord(String persianWord) {
        this.persianWord = persianWord;
    }

    public String getUrduMeaning() {
        return urduMeaning;
    }

    public void setUrduMeaning(String urduMeaning) {
        this.urduMeaning = urduMeaning;
    }
}
