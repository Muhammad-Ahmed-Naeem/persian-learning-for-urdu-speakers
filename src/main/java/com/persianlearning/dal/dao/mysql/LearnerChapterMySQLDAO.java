package com.persianlearning.dal.dao.mysql;

import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.dao.ILearnerChapterDAO;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.GlossaryEntry;

// UC-10 DAO: Learner Chapter Reading Access
public class LearnerChapterMySQLDAO implements ILearnerChapterDAO {

    @Override
    public List<Chapter> getAvailableChapters() {
        // TODO: UC-10 implement SQL query to fetch chapters for learner browsing
        return Collections.emptyList();
    }

    @Override
    public Chapter getChapterById(String chapterId) {
        // TODO: UC-10 implement SQL query to fetch chapter by ID
        return null;
    }

    @Override
    public List<ChapterComponent> getOrderedChapterComponents(String chapterId) {
        // TODO: UC-10 implement SQL query to fetch components ordered by order index ascending
        return Collections.emptyList();
    }

    @Override
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        // TODO: UC-10 implement SQL query to fetch glossary entries for chapter
        return Collections.emptyList();
    }

    @Override
    public boolean hasConfiguredQuestions(String chapterId) {
        // TODO: UC-10 implement SQL query checking if chapter has at least one configured question
        return false;
    }
}
