package com.persianlearning.dal.dao;

import com.persianlearning.model.Chapter;
import java.util.List;

public interface IChapterDAO {
	
    
    Chapter getChapterById(String id);
    
    List<Chapter> getAllChapters();
    
    boolean addChapter(Chapter chapter);
    boolean updateChapter(Chapter chapter);
    boolean deleteChapter(String id);
}
