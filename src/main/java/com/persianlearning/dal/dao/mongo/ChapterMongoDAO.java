package com.persianlearning.dal.dao.mongo;

import com.persianlearning.dal.dao.IChapterDAO;
import com.persianlearning.model.Chapter;

import java.util.Collections;
import java.util.List;

public class ChapterMongoDAO implements IChapterDAO {

    @Override
    public boolean addChapter(Chapter chapter) {
     
        return false;
    }

    @Override
    public Chapter getChapterById(String id) 
    {
        
        return null;
    }

    @Override
    public List<Chapter> getAllChapters() {
        return Collections.emptyList();
    }

    @Override
    public boolean updateChapter(Chapter chapter) {
      
    	
        return false;
    }

    @Override
    public boolean deleteChapter(String id) 
    {
  
        return false;
    }
}
