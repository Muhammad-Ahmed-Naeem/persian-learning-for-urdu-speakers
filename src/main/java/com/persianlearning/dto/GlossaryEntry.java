package com.persianlearning.dto;

import java.io.Serializable;

public class GlossaryEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    private String entryId;
    private String chapterId;
    private String persianWord;
    private String urduMeaning;

    public GlossaryEntry(String entryId, String chapterId, String persianWord, String urduMeaning) {
        this.entryId = entryId;
        this.chapterId = chapterId;
        this.persianWord = persianWord;
        this.urduMeaning = urduMeaning;
    }

    public String getEntryId() {
        return entryId;
    }

    public String getChapterId() {
        return chapterId;
    }

    public String getPersianWord() {
        return persianWord;
    }

    public String getUrduMeaning() {
        return urduMeaning;
    }
}
