package com.persianlearning.business.bo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.patterns.observer.Observable;
import com.persianlearning.patterns.observer.Observer;

// Common BO for managing chapter exercise configurations
public class ExerciseConfigBO extends Observable {

    private final IDALFacade dalFacade;

    public ExerciseConfigBO(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    public List<ExerciseType> getSupportedExerciseTypes() {
        return Arrays.asList(ExerciseType.values());
    }

    public List<ExerciseType> getConfiguredTypes(String chapterId) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return dalFacade.getConfiguredTypes(chapterId);
    }

    public ValidationResult saveConfiguredTypes(String chapterId, List<ExerciseType> types) {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            return ValidationResult.error("chapterId", "Chapter ID cannot be empty.");
        }
        if (dalFacade.getChapterById(chapterId) == null) {
            return ValidationResult.error("chapterId", "Selected chapter does not exist.");
        }
        boolean ok = dalFacade.saveConfiguredTypes(chapterId, types);
        if (ok) {
            notifyObservers();
            return ValidationResult.ok();
        }
        return ValidationResult.error("general", "Could not save exercise types.");
    }

    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
