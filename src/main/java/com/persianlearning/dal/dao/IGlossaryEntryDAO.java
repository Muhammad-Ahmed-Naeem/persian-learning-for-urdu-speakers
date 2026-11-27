package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.GlossaryEntry;

public interface IGlossaryEntryDAO {
	
    
    
    List<GlossaryEntry> getEntriesByChapterId(String chapterId);
    GlossaryEntry getEntryById(String id);
    GlossaryEntry getEntryByPersianWord(String persian);
    
    boolean addEntry(GlossaryEntry entry);
    boolean updateEntry(GlossaryEntry entry);
    boolean deleteEntry(String id);
    boolean deleteEntriesByChapterId(String chapterId);
}
