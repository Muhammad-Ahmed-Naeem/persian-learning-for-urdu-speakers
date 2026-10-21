package com.persianlearning.presentation.controller;

import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.model.Chapter;
import com.persianlearning.model.ChapterComponent;
import com.persianlearning.model.ComponentType;
import com.persianlearning.presentation.view.ChapterStructureView;

import java.util.List;
import java.util.Objects;

public class ChapterStructureController {
    private final ChapterStructureBO structureBO;
    private final ChapterStructureView view;

    public ChapterStructureController(ChapterStructureBO structureBO, ChapterStructureView view) {
        this.structureBO = Objects.requireNonNull(structureBO, "Structure BO is required.");
        this.view = Objects.requireNonNull(view, "Structure view is required.");
        this.view.setController(this);
    }

    public void showSupportedComponents() {
        view.displaySupportedComponents(structureBO.getSupportedComponents());
    }

    /** Returns chapter choices; lookup failures propagate to the selection caller. */
    public List<Chapter> getAvailableChapters() {
        return structureBO.getAvailableChapters();
    }

    /** Loads the saved structure when a chapter is opened in the UC-02 view. */
    public void loadStructure(String id) {
        List<ChapterComponent> components;
        try {
            components = structureBO.getStructure(id);
        } catch (IllegalArgumentException e) {
            view.displayMessage(e.getMessage());
            return;
        } catch (DataAccessException e) {
            view.displayMessage("Could not load the chapter structure. Please try again.");
            return;
        }
        view.displayStructure(components);
    }

    public void saveStructure(String id, List<ComponentType> types) {
        ValidationResult result;
        try {
            result = structureBO.configureStructure(id, types);
        } catch (DataAccessException e) {
            view.displayMessage("Could not confirm whether the structure was saved. "
                    + "Reload the chapter before trying again.");
            return;
        }
        if (!result.isValid()) {
            view.displayMessage(result.getMessage());
            return;
        }

        List<ChapterComponent> savedStructure;
        try {
            savedStructure = structureBO.getStructure(id);
        } catch (DataAccessException | IllegalArgumentException e) {
            view.displayMessage("Chapter structure saved, but it could not be reloaded. "
                    + "Reopen the chapter to refresh the view.");
            return;
        }
        view.displayStructure(savedStructure);
        view.displayMessage("Chapter structure saved successfully.");
    }
}
