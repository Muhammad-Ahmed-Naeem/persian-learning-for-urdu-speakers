package com.persianlearning.business.bo;

import java.util.Collections;
import java.util.List;

import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// UC-10 BO: Browse, Select, and Read a Chapter
// Responsible for exposing chapter list ordered reading components and glossary to learner
public class LearnerChapterBO extends Observable {

    private final IDALFacade dalFacade;

    public LearnerChapterBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    // UC-10: FR-LC-01 get list of all available chapters for learner browsing
    public List<Chapter> getAvailableChapters() {
        return dalFacade.getAvailableChapters();
    }

    // UC-10: FR-LC-02 get chapter metadata by identifier
    public Chapter getChapter(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return null;
        }
        return dalFacade.getChapterById(chapterId.trim());
    }

    // UC-10: FR-LC-03 and FR-LC-04 present chapter components in administrator configured order
    public List<ChapterComponent> getChapterReadingComponents(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return dalFacade.getOrderedChapterComponents(chapterId.trim());
    }

    // UC-10: FR-LC-05 view glossary associated with selected chapter
    public List<GlossaryEntry> getChapterGlossary(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return dalFacade.getChapterGlossary(chapterId.trim());
    }

    // UC-10: FR-LC-06 and BR-06 precondition check if chapter has at least one configured question
    public boolean hasQuestions(String chapterId) {
        return dalFacade.hasConfiguredQuestions(chapterId);
    }

    // UC-10: get active exercise types configured for chapter
    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return dalFacade.getConfiguredTypes(chapterId.trim());
    }

    // Notifies observers when chapter list changes or updates occur
    public void publishUpdates() {
        notifyObservers();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
