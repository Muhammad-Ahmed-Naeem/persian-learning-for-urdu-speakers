package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.GlossaryEntry;

// UC-10 DAO interface: Learner Chapter Reading Access
public interface ILearnerChapterDAO {
    List<Chapter> getAvailableChapters();
    Chapter getChapterById(String chapterId);
    List<ChapterComponent> getOrderedChapterComponents(String chapterId);
    List<GlossaryEntry> getChapterGlossary(String chapterId);
    boolean hasConfiguredQuestions(String chapterId);
}
