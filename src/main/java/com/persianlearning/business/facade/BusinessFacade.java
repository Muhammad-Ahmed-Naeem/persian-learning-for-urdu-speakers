package com.persianlearning.business.facade;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;
import com.persianlearning.patterns.observer.Observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of IBusinessFacade. Coordinates all business objects
 * and encapsulates the business subsystem for the Presentation Layer.
 */
public class BusinessFacade implements IBusinessFacade {

    private final ChapterBO chapterBO;
    private final ChapterStructureBO structureBO;
    private final ChapterContentBO contentBO;
    private final GlossaryBO glossaryBO;

    public BusinessFacade(ChapterBO chapterBO,
                          ChapterStructureBO structureBO,
                          ChapterContentBO contentBO,
                          GlossaryBO glossaryBO) {
        this.chapterBO = chapterBO;
        this.structureBO = structureBO;
        this.contentBO = contentBO;
        this.glossaryBO = glossaryBO;
    }

    // === UC-01: Chapter Management ===

    @Override
    public ValidationResult createChapter(String title) {
        return chapterBO.createChapter(title);
    }

    @Override
    public List<ChapterDTO> getAllChapters() {
        return chapterBO.getAllChapterDTOs();
    }

    @Override
    public ChapterDTO getChapter(String id) {
        return chapterBO.getChapterDTO(id);
    }

    @Override
    public ValidationResult renameChapter(String id, String title) {
        return chapterBO.renameChapter(id, title);
    }

    @Override
    public String getDeleteWarning(String id) {
        return chapterBO.getDeleteWarning(id);
    }

    @Override
    public ValidationResult deleteChapter(String id, boolean confirmed) {
        return chapterBO.deleteChapter(id, confirmed);
    }

    @Override
    public void addChapterObserver(Observer observer) {
        chapterBO.addObserver(observer);
    }

    @Override
    public void removeChapterObserver(Observer observer) {
        chapterBO.removeObserver(observer);
    }

    // === UC-02: Chapter Structure ===

    @Override
    public List<ComponentType> getSupportedComponents() {
        return structureBO.getSupportedComponents();
    }

    @Override
    public List<Chapter> getAvailableChapters() {
        return structureBO.getAvailableChapters();
    }

    @Override
    public List<ChapterComponent> getStructure(String id) {
        return structureBO.getStructure(id);
    }

    @Override
    public List<ChapterComponentDTO> getStructureDTO(String id) {
        List<ChapterComponent> components = structureBO.getStructure(id);
        List<ChapterComponentDTO> dtos = new ArrayList<>();
        if (components != null) {
            for (ChapterComponent c : components) {
                if (c != null) {
                    dtos.add(new ChapterComponentDTO(c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()));
                }
            }
        }
        return dtos;
    }

    @Override
    public ValidationResult configureStructure(String id, List<ComponentType> types) {
        return structureBO.configureStructure(id, types);
    }

    // === UC-03: Instructional Content ===

    @Override
    public List<ChapterComponent> getConfiguredComponents(String id) {
        return contentBO.getConfiguredComponents(id);
    }

    @Override
    public List<ChapterComponentDTO> getConfiguredComponentDTOs(String id) {
        List<ChapterComponent> components = contentBO.getConfiguredComponents(id);
        List<ChapterComponentDTO> dtos = new ArrayList<>();
        if (components != null) {
            for (ChapterComponent c : components) {
                if (c != null) {
                    dtos.add(new ChapterComponentDTO(c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()));
                }
            }
        }
        return dtos;
    }

    @Override
    public ValidationResult saveContent(String componentId, String content) {
        return contentBO.saveContent(componentId, content);
    }

    @Override
    public ValidationResult removeContent(String componentId) {
        return contentBO.removeContent(componentId);
    }

    @Override
    public boolean isChapterComplete(String id) {
        return contentBO.isChapterComplete(id);
    }

    // === UC-04: Glossary Management ===

    @Override
    public List<Chapter> getGlossaryChapters() {
        return glossaryBO.getChapters();
    }

    @Override
    public ValidationResult addGlossaryEntry(String chapterId, String persian, String urdu) {
        return glossaryBO.addEntry(chapterId, persian, urdu);
    }

    @Override
    public List<GlossaryEntry> getGlossaryEntries(String chapterId) {
        return glossaryBO.getEntries(chapterId);
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntryDTOs(String chapterId) {
        List<GlossaryEntry> entries = glossaryBO.getEntries(chapterId);
        List<GlossaryEntryDTO> dtos = new ArrayList<>();
        if (entries != null) {
            for (GlossaryEntry g : entries) {
                if (g != null) {
                    dtos.add(new GlossaryEntryDTO(g.getEntryId(), g.getChapterId(), g.getPersianWord(), g.getUrduMeaning()));
                }
            }
        }
        return dtos;
    }

    @Override
    public GlossaryEntry getGlossaryEntry(String entryId) {
        return glossaryBO.getEntry(entryId);
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryDTO(String entryId) {
        GlossaryEntry g = glossaryBO.getEntry(entryId);
        if (g == null) {
            return null;
        }
        return new GlossaryEntryDTO(g.getEntryId(), g.getChapterId(), g.getPersianWord(), g.getUrduMeaning());
    }

    @Override
    public ValidationResult updateGlossaryEntry(String entryId, String persian, String urdu) {
        return glossaryBO.updateEntry(entryId, persian, urdu);
    }

    @Override
    public String getGlossaryDeleteWarning(String entryId) {
        return glossaryBO.getDeleteWarning(entryId);
    }

    @Override
    public ValidationResult deleteGlossaryEntry(String entryId, boolean confirmed) {
        return glossaryBO.deleteEntry(entryId, confirmed);
    }
}
