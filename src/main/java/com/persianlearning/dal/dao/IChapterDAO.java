package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.Chapter;

public interface IChapterDAO {
	
    
    Chapter getChapterById(String id);
    
    List<Chapter> getAllChapters();
    
    boolean addChapter(Chapter chapter);
    boolean updateChapter(Chapter chapter);
    boolean deleteChapter(String id);
}
