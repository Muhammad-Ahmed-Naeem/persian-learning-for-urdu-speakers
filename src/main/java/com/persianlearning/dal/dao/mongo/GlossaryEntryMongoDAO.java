package com.persianlearning.dal.dao.mongo;

import com.persianlearning.dal.dao.IGlossaryEntryDAO;
import com.persianlearning.model.GlossaryEntry;

import java.util.Collections;
import java.util.List;

public class GlossaryEntryMongoDAO implements IGlossaryEntryDAO {

    @Override
    public boolean addEntry(GlossaryEntry entry) {

        return false;
    }

    @Override
    public List<GlossaryEntry> getEntriesByChapterId(String chapterId) {
       
    	
        return Collections.emptyList();
    }

    @Override
    public GlossaryEntry getEntryById(String id) 
    {
       
        return null;
    }

    @Override
    public GlossaryEntry getEntryByPersianWord(String persian) {
        
        return null;
    }

    @Override
    public boolean updateEntry(GlossaryEntry entry) {
       
        return false;
    }

    @Override
    public boolean deleteEntry(String id) {
  
        return false;
    }

    @Override
    public boolean deleteEntriesByChapterId(String chapterId) {
      
    	
        return false;
    }
}
