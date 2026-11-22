package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ContentValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;

import java.util.Collections;
import java.util.List;

public class ChapterContentBO {
    private final IDALFacade dalFacade;
    private final ContentValidator validator;

    public ChapterContentBO(IDALFacade dalFacade) {
        if (dalFacade == null) {
            throw new IllegalArgumentException("DAL facade cannot be null");
        }
        this.dalFacade = dalFacade;
        this.validator = new ContentValidator();
    }

    public List<ChapterComponent> getConfiguredComponents(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<ChapterComponent> components = dalFacade.getComponentsByChapterId(id.trim());
            return components != null ? components : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public ValidationResult saveContent(String componentId, String content) {
        if (componentId == null || componentId.trim().isEmpty()) {
            return ValidationResult.error("componentId", "Component ID cannot be empty.");
        }
        ValidationResult result = validator.validateContent(content);
        if (!result.isValid()) {
            return result;
        }
        try {
            boolean saved = dalFacade.updateComponentContent(componentId.trim(), content);
            if (saved) {
                return ValidationResult.ok();
            } else {
                return ValidationResult.error("content", "Failed to save content. Please try again.");
            }
        } catch (Exception e) {
            return ValidationResult.error("general", "An error occurred while saving content: " + e.getMessage());
        }
    }

    public ValidationResult removeContent(String componentId) {
        if (componentId == null || componentId.trim().isEmpty()) {
            return ValidationResult.error("componentId", "Component ID cannot be empty.");
        }
        try {
            boolean done = dalFacade.updateComponentContent(componentId.trim(), "");
            if (done) {
                return ValidationResult.ok();
            } else {
                return ValidationResult.error("content", "Failed to remove content. Please try again.");
            }
        } catch (Exception e) {
            return ValidationResult.error("general", "An error occurred while removing content: " + e.getMessage());
        }
    }

    public boolean isChapterComplete(String id) {
        if (id == null || id.trim().isEmpty()) {
            return false;
        }
        try {
            List<ChapterComponent> components = dalFacade.getComponentsByChapterId(id.trim());
            if (components == null || components.isEmpty()) {
                return false;
            }
            for (ChapterComponent c : components) {
                if (c == null || !checkComponentDone(c, id.trim())) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean checkComponentDone(ChapterComponent c, String chapterId) {
        if (c.getType() == ComponentType.GLOSSARY) {
            List<GlossaryEntry> entries = dalFacade.getEntriesByChapterId(chapterId);
            return entries != null && !entries.isEmpty();
        }
        String text = c.getContent();
        if (text == null) {
            return false;
        }
        return !text.trim().isEmpty();
    }
}
