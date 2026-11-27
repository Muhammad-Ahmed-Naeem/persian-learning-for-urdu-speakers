package com.persianlearning.business.bo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.persianlearning.business.validation.StructureValidator;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

public class ChapterStructureBO extends Observable {
    private final IDALFacade dalFacade;
    private final StructureValidator validator;

    public ChapterStructureBO(IDALFacade dalFacade) {
        this.dalFacade = Objects.requireNonNull(dalFacade, "DAL facade is required.");
        this.validator = new StructureValidator();
    }

    public List<ComponentType> getSupportedComponents() {
        return Collections.unmodifiableList(Arrays.asList(ComponentType.values()));
    }

    /** Chapter choices load karo; saved structures stay unchanged. */
    public List<Chapter> getAvailableChapters() {
        List<Chapter> chapters = dalFacade.getAllChapters();
        if (chapters == null) {
            throw new DataAccessException("Unable to load available chapters.",
                    new IllegalStateException("Chapter lookup returned null."));
        }
        return chapters;
    }

    public List<ChapterComponent> getStructure(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter ID is required.");
        }
        return dalFacade.getComponentsByChapterId(id.trim());
    }

    public ValidationResult configureStructure(String id, List<ComponentType> types) {
        if (id == null || id.trim().isEmpty()) {
            return ValidationResult.error("id", "Chapter ID is required.");
        }

        // List ki copy lo - keep the caller's selection unchanged.
        List<ComponentType> requestedTypes;
        if (types == null) {
            requestedTypes = null;
        } else {
            requestedTypes = new ArrayList<>(types);
        }

        ValidationResult validation = validator.validateStructure(requestedTypes);
        if (!validation.isValid()) {
            return validation;
        }

        String chapterId = id.trim();
        try {
            if (dalFacade.getChapterById(chapterId) == null) {
                return ValidationResult.error("id", "Chapter was not found or could not be loaded.");
            }

            Map<ComponentType, ChapterComponent> existingByType = new EnumMap<>(ComponentType.class);
            for (ChapterComponent component : dalFacade.getComponentsByChapterId(chapterId)) {
                existingByType.put(component.getType(), component);
            }

            List<ChapterComponent> configured = new ArrayList<>();
            for (int index = 0; index < requestedTypes.size(); index++) {
                ComponentType type = requestedTypes.get(index);
                ChapterComponent existing = existingByType.get(type);
                String componentId;
                String content;

                if (existing == null) {
                    componentId = UUID.randomUUID().toString();
                    content = "";
                } else {
                    // Purana component rakho - preserve its ID and content.
                    componentId = existing.getComponentId();
                    content = existing.getContent();
                }

                // Naya object banao; keep the saved ID and content for existing types.
                configured.add(new ChapterComponent(componentId, chapterId, type, index, content));
            }

            if (!dalFacade.saveStructure(chapterId, configured)) {
                return ValidationResult.error(
                        "general", "Could not save the chapter structure. Please try again.");
            }
        } catch (DataAccessException e) {
            return ValidationResult.error(
                    "general", "Could not configure the chapter structure. Please try again.");
        }

        notifyObservers();
        return ValidationResult.ok();
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
