package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.persianlearning.business.validation.GlossaryValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

public class GlossaryBO extends Observable {
	//using a string so i dont have to baar baar re write this 
    private static final String DUPLICATE_MESSAGE ="This Persian word already exists in the glossary. Please enter a different word.";

    private IDALFacade dalFacade;
    private GlossaryValidator validator;

    public GlossaryBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
        this.validator = new GlossaryValidator();
    }

    public List<Chapter> getChapters() {
        List<Chapter> chapters = dalFacade.getAllChapters();
        if (chapters == null) {
            return new ArrayList<Chapter>();
        }
        return chapters;
    }

    public ValidationResult addEntry(String chapterId, String persian, String urdu) {
        if (isBlank(chapterId)) {
            return ValidationResult.error("chapterId", "Please select a chapter first.");
        }

        // chapter needs to exist before adding a word remember okie 
        if (dalFacade.getChapterById(chapterId.trim()) == null) {
            return ValidationResult.error("chapterId", "Chapter not found");
        }

        ValidationResult validation = validator.validateEntry(persian, urdu);
        if (!validation.isValid()) {
            return validation;
        }

        String cleanPersian = persian.trim();
        String cleanUrdu = urdu.trim();

        // acha so basically dont let the same word get added twice so need a fucntion for that 
        if (isPersianWordTaken(cleanPersian, null)) {
            return ValidationResult.error("persian", DUPLICATE_MESSAGE);
        }

        // id is made by the system  admin just enters the details
        String entryId = UUID.randomUUID().toString();
        GlossaryEntry entry = new GlossaryEntry(entryId, chapterId.trim(), cleanPersian, cleanUrdu);

        boolean saved = dalFacade.addEntry(entry);
        if (!saved) {
            return ValidationResult.error("general", "Could not save glossary entry");
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public List<GlossaryEntry> getEntries(String chapterId) {
        if (isBlank(chapterId)) {
            return new ArrayList<GlossaryEntry>();
        }
        List<GlossaryEntry> entries = dalFacade.getEntriesByChapterId(chapterId.trim());
        if (entries == null) {
            return new ArrayList<GlossaryEntry>();
        }
        return entries;
    }

    public GlossaryEntry getEntry(String entryId) {
        if (isBlank(entryId)) {
            return null;
        }
        return dalFacade.getEntryById(entryId.trim());
    }

    public ValidationResult updateEntry(String entryId, String persian, String urdu) {
        if (isBlank(entryId)) {
            return ValidationResult.error("id", "Glossary entry ID is required");
        }

        GlossaryEntry existing = dalFacade.getEntryById(entryId.trim());
        if (existing == null) {
            return ValidationResult.error("id", "Glossary entry not found");
        }

        ValidationResult validation = validator.validateEntry(persian, urdu);
        if (!validation.isValid()) {
            // if validation fails just stop here and like keep old data as it is pheli ki tarah 
            return validation;
        }

        String cleanPersian = persian.trim();
        String cleanUrdu = urdu.trim();

        // ignore this entry or it might count as a duplicate of itself
        if (isPersianWordTaken(cleanPersian, existing.getEntryId())) {
            return ValidationResult.error("persian", DUPLICATE_MESSAGE);
        }

        GlossaryEntry updated = new GlossaryEntry(
                existing.getEntryId(), existing.getChapterId(), cleanPersian, cleanUrdu);

        boolean saved = dalFacade.updateEntry(updated);
        if (!saved) {
            return ValidationResult.error("general", "Could not update glossary entry");
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    public String getDeleteWarning(String entryId) {
        return "This glossary entry will be permanently deleted. Do you wish to continue?";
    }

    public ValidationResult deleteEntry(String entryId, boolean confirmed) {
        // dont delete unless admin confirms it first- important stuff
        if (!confirmed) {
            return ValidationResult.error("confirmation",
                    "Deletion was not confirmed. The glossary entry was not changed.");
        }

        if (isBlank(entryId)) {
            return ValidationResult.error("id", "Glossary entry ID is required");
        }

        if (dalFacade.getEntryById(entryId.trim()) == null) {
            return ValidationResult.error("id", "Glossary entry not found");
        }

        boolean deleted = dalFacade.deleteEntry(entryId.trim());
        if (!deleted) {
            return ValidationResult.error("general", "Could not delete glossary entry");
        }
        notifyObservers();
        return ValidationResult.ok();
    }

    private boolean isPersianWordTaken(String persian, String excludeEntryId) {
        GlossaryEntry found = dalFacade.getEntryByPersianWord(persian);
        if (found == null) {
            return false;
        }
        // ye fucntion tells the same entry does not count as a duplicate
        return !found.getEntryId().equals(excludeEntryId);
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
