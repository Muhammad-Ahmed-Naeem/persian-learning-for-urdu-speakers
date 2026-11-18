package com.persianlearning.business.bo;

import com.persianlearning.business.validation.ChapterValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.model.Chapter;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChapterBO extends Observable {

    private IDALFacade dalFacade;
    private ChapterValidator validator;

    public ChapterBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
        this.validator = new ChapterValidator();
    }

    public ValidationResult createChapter(String title) {
        ValidationResult validation = validator.validateTitle(title);
        if (!validation.isValid()) {
            return validation;
        }

        if (isTitleDuplicate(title, null)) {
            return ValidationResult.error("title", "A chapter with this title already exists.");
        }

        String chapterId = UUID.randomUUID().toString();
        Chapter chapter = new Chapter(chapterId, title.trim());

        boolean saved = dalFacade.addChapter(chapter);
        if (!saved) {
            return ValidationResult.error("general", "Could not save chapter to database");
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    public List<Chapter> getAllChapters() {
        return dalFacade.getAllChapters();
    }

    public List<ChapterDTO> getAllChapterDTOs() {
        List<Chapter> chapters = getAllChapters();
        List<ChapterDTO> dtos = new ArrayList<>();
        if (chapters != null) {
            for (Chapter c : chapters) {
                if (c != null) {
                    dtos.add(new ChapterDTO(c.getChapterId(), c.getTitle()));
                }
            }
        }
        return dtos;
    }

    public Chapter getChapter(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        return dalFacade.getChapterById(id.trim());
    }

    public ChapterDTO getChapterDTO(String id) {
        Chapter chapter = getChapter(id);
        if (chapter == null) {
            return null;
        }
        return new ChapterDTO(chapter.getChapterId(), chapter.getTitle());
    }

    public ValidationResult renameChapter(String id, String title) {
        if (id == null || id.trim().isEmpty()) {
            return ValidationResult.error("id", "Chapter ID is required");
        }

        Chapter chapter = dalFacade.getChapterById(id.trim());
        if (chapter == null) {
            return ValidationResult.error("id", "Chapter not found");
        }

        ValidationResult validation = validator.validateTitle(title);
        if (!validation.isValid()) {
            return validation;
        }

        if (isTitleDuplicate(title, id.trim())) {
            return ValidationResult.error("title", "A chapter with this title already exists.");
        }

        chapter.setTitle(title.trim());
        boolean updated = dalFacade.updateChapter(chapter);
        if (!updated) {
            return ValidationResult.error("general", "Could not update chapter");
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String id) {
        return "Deleting this chapter will permanently delete all of its components and glossary entries. Do you wish to continue?";
    }

    public ValidationResult deleteChapter(String id, boolean confirmed) {
        if (!confirmed) {
            return ValidationResult.error("confirmation", "Deletion was not confirmed");
        }

        if (id == null || id.trim().isEmpty()) {
            return ValidationResult.error("id", "Chapter ID is required");
        }

        Chapter chapter = dalFacade.getChapterById(id.trim());
        if (chapter == null) {
            return ValidationResult.error("id", "Chapter not found");
        }

        boolean deleted = dalFacade.deleteChapterCascade(id.trim());
        if (!deleted) {
            return ValidationResult.error("general", "Could not delete chapter");
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    private boolean isTitleDuplicate(String title, String excludeChapterId) {
        if (title == null) {
            return false;
        }
        String cleanTitle = title.trim();

        List<Chapter> chapters = dalFacade.getAllChapters();
        if (chapters != null) {
            for (Chapter c : chapters) {
                if (c == null || c.getTitle() == null) {
                    continue;
                }
                if (excludeChapterId != null && excludeChapterId.equals(c.getChapterId())) {
                    continue;
                }
                if (c.getTitle().trim().equalsIgnoreCase(cleanTitle)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
