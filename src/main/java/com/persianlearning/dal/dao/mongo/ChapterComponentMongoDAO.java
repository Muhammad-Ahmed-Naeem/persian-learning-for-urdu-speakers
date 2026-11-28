package com.persianlearning.dal.dao.mongo;

import com.persianlearning.dal.dao.IChapterComponentDAO;
import com.persianlearning.model.ChapterComponent;

import java.util.Collections;
import java.util.List;

public class ChapterComponentMongoDAO implements IChapterComponentDAO {

    @Override
    public boolean saveStructure(String chapterId, List<ChapterComponent> components) {
      
        return false;
    }

    @Override
    public List<ChapterComponent> getComponentsByChapterId(String chapterId) {
        
        return Collections.emptyList();
    }

    @Override
    public ChapterComponent getComponentById(String id) {
        return null;
    }

    @Override
    public boolean updateComponentContent(String id, String content) {
        
        return false;
    }

    @Override
    public boolean deleteComponent(String id) {
        
        return false;
    }

    @Override
    public boolean deleteComponentsByChapterId(String chapterId) {
        
        return false;
    }
}
