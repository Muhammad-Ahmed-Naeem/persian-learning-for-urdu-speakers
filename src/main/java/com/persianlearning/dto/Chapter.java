package com.persianlearning.dto;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Chapter implements Serializable {

    private static final long serialVersionUID = 1L;
	
    private String chapterId;
    private String title;
    private int version;
    
    private List<ChapterComponent> components;
    private List<GlossaryEntry> glossaryEntries;

    
    public Chapter(String chapterId, String title) 
    {
        this(chapterId, title, 1);
    }

    public Chapter(String chapterId, String title, int version) {
        this.version = version;
        this.chapterId = chapterId;
        this.title = title;
        this.components = new ArrayList<>();
        this.glossaryEntries = new ArrayList<>();
    }

    
    //setters and getters
    public String getChapterId() {
    	
        return chapterId;
    }

    public String getTitle() {
    	
        return title;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<ChapterComponent> getComponents() {
    	
        return components;
    }

    public List<GlossaryEntry> getGlossaryEntries() 
    {
        return glossaryEntries;
    }
}
