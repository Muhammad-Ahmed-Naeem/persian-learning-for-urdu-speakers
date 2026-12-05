package com.persianlearning.dto;

import java.io.Serializable;

public class GlossaryEntryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String entryId;
    private String chapterId;
    private String persianWord;
    private String urduMeaning;
    private int version;

    public GlossaryEntryDTO() {
    }

    public GlossaryEntryDTO(String entryId, String chapterId, String persianWord, String urduMeaning) {
        this(entryId, chapterId, persianWord, urduMeaning, 0);
    }

    public GlossaryEntryDTO(String entryId, String chapterId, String persianWord, String urduMeaning, int version) {
        this.entryId = entryId;
        this.chapterId = chapterId;
        this.persianWord = persianWord;
        this.urduMeaning = urduMeaning;
        this.version = version;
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

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
