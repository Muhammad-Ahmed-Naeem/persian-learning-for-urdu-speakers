package com.persianlearning.presentation.view;

import java.util.List;
import java.util.Objects;

import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.presentation.view.ChapterStructureView;

/**
 * @deprecated Retained strictly as a legacy adapter for backward compatibility
 * with existing unit and integration test suites. The active application uses
 * {@link com.persianlearning.business.facade.IBusinessFacade} as the single entry
 * point from the Presentation Layer into the Business Logic Layer.
 */
@Deprecated
public class ChapterStructureController implements ChapterStructureActions {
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

    /** Chapter choices return karo; the view handles lookup errors. */
    public List<Chapter> getAvailableChapters() {
        return structureBO.getAvailableChapters();
    }

    /** Chapter open hone par uska saved structure view mein dikhao. */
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

        // Save ke baad reload karo - display persisted IDs and order.
        List<ChapterComponent> savedStructure;
        try {
            savedStructure = structureBO.getStructure(id);
        } catch (DataAccessException | IllegalArgumentException e) {
            // Save ho chuka hai - report the refresh failure separately.
            view.displayMessage("Chapter structure saved, but it could not be reloaded. "
                    + "Reopen the chapter to refresh the view.");
            return;
        }
        view.displayStructure(savedStructure);
        view.displayMessage("Chapter structure saved successfully.");
    }
}
