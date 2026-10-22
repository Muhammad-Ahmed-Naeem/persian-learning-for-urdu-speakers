package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ContentValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.model.GlossaryEntry;

import java.util.List;

public class ChapterContentBO {
    private IDALFacade dalFacade;
    private ContentValidator validator;

    public ChapterContentBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
        this.validator = new ContentValidator();
    }

    public List<ChapterComponent> getConfiguredComponents(String id) {
        return dalFacade.getComponentsByChapterId(id);
    }

    public ValidationResult saveContent(String componentId, String content) {
        ValidationResult result = validator.validateContent(content);
        if (!result.isValid()) {
            return result;
        }
        boolean saved = dalFacade.updateComponentContent(componentId, content);
        if (saved) {
            return ValidationResult.ok();
        } else {
            return ValidationResult.error("content", "Failed to save content. Please try again.");
        }
    }

    public ValidationResult removeContent(String componentId) {
        // removeContent bypasses validator is gonna set content to empty string
        // shouldnt call deleteComponent as that would break chapter structure
        boolean done = dalFacade.updateComponentContent(componentId, "");
        if (done) {
            return ValidationResult.ok();
        } else {
            return ValidationResult.error("content", "Failed to remove content. Please try again.");
        }
    }

    public boolean isChapterComplete(String id) {
        List<ChapterComponent> components = dalFacade.getComponentsByChapterId(id);
        if (components == null || components.isEmpty()) {
            return false;
        }
        for (ChapterComponent c : components) {
            boolean componentDone = checkComponentDone(c, id);
            if (!componentDone) {
                return false;
            }
        }
        return true;
    }

    private boolean checkComponentDone(ChapterComponent c, String chapterId) {
        if (c.getType() == ComponentType.GLOSSARY) {
            List<GlossaryEntry> entries = dalFacade.getEntriesByChapterId(chapterId);
            if (entries == null || entries.isEmpty()) {
                return false;
            }
            return true;
        }
        String text = c.getContent();
        if (text == null) {
            return false;
        }
        if (text.trim().isEmpty()) {
            return false;
        }
        return true;
    }
}