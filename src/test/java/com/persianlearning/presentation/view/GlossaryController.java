package com.persianlearning.presentation.view;

import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.presentation.view.GlossaryView;

/**
 * @deprecated Retained strictly as a legacy adapter for backward compatibility
 * with existing unit and integration test suites. The active application uses
 * {@link com.persianlearning.business.facade.IBusinessFacade} as the single entry
 * point from the Presentation Layer into the Business Logic Layer.
 */
@Deprecated
public class GlossaryController implements GlossaryActions {
    private GlossaryBO glossaryBO;
    private GlossaryView view;

    // remember which chapter is open rn so code for it 
    private String currentChapterId;

    public GlossaryController(GlossaryBO glossaryBO, GlossaryView view) {
        this.glossaryBO = glossaryBO;
        this.view = view;
        this.view.setController(this);
    }

    public void showChapters() {
        view.displayChapters(glossaryBO.getChapters());
    }

    public void showGlossary(String chapterId) {
        this.currentChapterId = chapterId;
        view.displayGlossary(glossaryBO.getEntries(chapterId));
    }

    public void viewEntry(String entryId) {
        GlossaryEntry entry = glossaryBO.getEntry(entryId);
        if (entry != null) {
            view.displayEntry(entry);
        } else {
            view.displayMessage("Glossary entry not found.");
        }
    }

    public void addEntry(String chapterId, String persian, String urdu) {
        ValidationResult result = glossaryBO.addEntry(chapterId, persian, urdu);
        if (result.isValid()) {
            view.displayMessage("Glossary entry added successfully.");
            showGlossary(chapterId);
        } else {
            view.displayMessage(result.getMessage());
        }
    }

    public void editEntry(String entryId, String persian, String urdu) {
        ValidationResult result = glossaryBO.updateEntry(entryId, persian, urdu);
        if (result.isValid()) {
            view.displayMessage("Glossary entry updated successfully.");
            refresh();
        } else {
            view.displayMessage(result.getMessage());
        }
    }

    public String getDeleteWarning(String entryId) {
        return glossaryBO.getDeleteWarning(entryId);
    }

    // ask first before deleting important stuff
    public void deleteEntry(String entryId, boolean confirmed) {
        ValidationResult result = glossaryBO.deleteEntry(entryId, confirmed);
        if (result.isValid()) {
            view.displayMessage("Glossary entry deleted successfully.");
            refresh();
        } else {
            view.displayMessage(result.getMessage());
        }
    }

    // refresh only if a chapter is actually selected note it 
    private void refresh() {
        if (currentChapterId != null) {
            showGlossary(currentChapterId);
        }
    }
}