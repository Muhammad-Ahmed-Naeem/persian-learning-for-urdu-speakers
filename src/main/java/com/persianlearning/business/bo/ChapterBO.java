package com.persianlearning.business.bo;

import com.persianlearning.patterns.observer.ChapterSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.validation.ChapterValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

public class ChapterBO extends Observable implements ChapterSnapshot {

    private IDALFacade dalFacade;
    private ChapterValidator validator;
    private final List<Chapter> chapterSnapshot = new ArrayList<Chapter>();

    public ChapterBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
        this.validator = new ChapterValidator();
    }

    public synchronized ValidationResult createChapter(String title) {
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

        chapterSnapshot.add(new Chapter(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion()));
        notifyObservers();
        return ValidationResult.ok();
    }

    public synchronized void publishChapters() {
        chapterSnapshot.clear();
        List<Chapter> loaded = dalFacade.getAllChapters();
        if (loaded != null) {
            for (int i = 0; i < loaded.size(); i++) {
                Chapter chapter = loaded.get(i);
                if (chapter != null) {
                    chapterSnapshot.add(new Chapter(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion()));
                }
            }
        }
        notifyObservers();
    }

    public synchronized List<Chapter> currentChapters() {
        List<Chapter> copy = new ArrayList<Chapter>();
        for (int i = 0; i < chapterSnapshot.size(); i++) {
            Chapter chapter = chapterSnapshot.get(i);
            copy.add(new Chapter(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion()));
        }
        return copy;
    }

    public List<Chapter> getAllChapters() {
        return currentChapters();
    }

    public List<ChapterDTO> getAllChapterDTOs() {
        List<ChapterDTO> result = new ArrayList<>();
        for (Chapter chapter : dalFacade.getAllChapters()) {
            result.add(new ChapterDTO(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion()));
        }
        return result;
    }

    public synchronized List<ChapterDTO> currentChapterDTOs() {
        List<ChapterDTO> dtos = new ArrayList<ChapterDTO>();
        for (int i = 0; i < chapterSnapshot.size(); i++) {
            Chapter chapter = chapterSnapshot.get(i);
            dtos.add(new ChapterDTO(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion()));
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
        return new ChapterDTO(chapter.getChapterId(), chapter.getTitle(), chapter.getVersion());
    }

    public ValidationResult renameChapter(String id, String title) {
        return renameChapter(id, title, null);
    }

    public synchronized ValidationResult renameChapter(String id, String title, Integer expectedVersion) {
        if (id == null || id.trim().isEmpty()) {
            return ValidationResult.error("id", "Chapter ID is required");
        }

        Chapter chapter = dalFacade.getChapterById(id.trim());
        if (chapter == null) {
            return ValidationResult.error("id", "Chapter not found");
        }

        if (expectedVersion != null && expectedVersion != chapter.getVersion()) {
            throw new com.persianlearning.contract.ConcurrencyConflictException("title", "Chapter", id,
                    expectedVersion, chapter.getVersion(), "The chapter title has changed since you opened it.");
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

        for (int i = 0; i < chapterSnapshot.size(); i++) {
            if (id.trim().equals(chapterSnapshot.get(i).getChapterId())) {
                chapterSnapshot.get(i).setTitle(title.trim());
                chapterSnapshot.get(i).setVersion(chapter.getVersion());
            }
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String id) {
        return "Deleting this chapter will permanently delete all of its components and glossary entries. Do you wish to continue?";
    }

    public synchronized ValidationResult deleteChapter(String id, boolean confirmed) {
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

        for (int i = chapterSnapshot.size() - 1; i >= 0; i--) {
            if (id.trim().equals(chapterSnapshot.get(i).getChapterId())) {
                chapterSnapshot.remove(i);
            }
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
