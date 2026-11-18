package com.persianlearning.business.facade;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.patterns.observer.Observer;

import java.util.List;

/**
 * Unified business facade acting as the single entry point from the
 * Presentation Layer into the Business Logic Layer.
 */
public interface IBusinessFacade {

    // === UC-01: Chapter Management ===
    ValidationResult createChapter(String title);
    List<ChapterDTO> getAllChapters();
    ChapterDTO getChapter(String id);
    ValidationResult renameChapter(String id, String title);
    String getDeleteWarning(String id);
    ValidationResult deleteChapter(String id, boolean confirmed);
    void addChapterObserver(Observer observer);
    void removeChapterObserver(Observer observer);

    // === UC-02: Chapter Structure ===
    List<ComponentType> getSupportedComponents();
    List<Chapter> getAvailableChapters();
    List<ChapterComponent> getStructure(String id);
    List<ChapterComponentDTO> getStructureDTO(String id);
    ValidationResult configureStructure(String id, List<ComponentType> types);

    // === UC-03: Instructional Content ===
    List<ChapterComponent> getConfiguredComponents(String id);
    List<ChapterComponentDTO> getConfiguredComponentDTOs(String id);
    ValidationResult saveContent(String componentId, String content);
    ValidationResult removeContent(String componentId);
    boolean isChapterComplete(String id);

    // === UC-04: Glossary Management ===
    List<Chapter> getGlossaryChapters();
    ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu);
    List<GlossaryEntry> getGlossaryEntries(String chapterId);
    List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId);
    GlossaryEntry getGlossaryEntry(String entryId);
    GlossaryEntryDTO getGlossaryEntryDTO(String entryId);
    ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu);
    String getGlossaryDeleteWarning(String entryId);
    ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed);
}
