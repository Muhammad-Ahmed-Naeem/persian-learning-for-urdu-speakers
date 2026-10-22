package com.persianlearning.presentation.controller;

import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.presentation.view.ChapterContentView;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.model.ChapterComponent;

import java.util.List;

public class ChapterContentController {
    private ChapterContentBO contentBO;
    private ChapterContentView view;

    public ChapterContentController(ChapterContentBO contentBO, ChapterContentView view) {
        this.contentBO = contentBO;
        this.view = view;
        this.view.setController(this);
    }

    public List<ChapterComponent> loadConfiguredComponents(String chapterId) {
        return contentBO.getConfiguredComponents(chapterId);
    }
    
    
    public void showConfiguredComponents(String id) {
    	List<ChapterComponent> components = contentBO.getConfiguredComponents(id);
        view.displayConfiguredComponents(components);
    }

    public void saveContent(String componentId, String content) {
    	 ValidationResult result = contentBO.saveContent(componentId, content);
         if (result.isValid()) {
             view.displayMessage("Content saved successfully.");
         } else {
             view.displayMessage(result.getMessage());
         }
    }

    public void removeContent(String componentId) {
        if (componentId == null || componentId.trim().isEmpty()) {
            view.displayMessage("Koi component select nahi hua.");
            return;
        }
        ValidationResult result = contentBO.removeContent(componentId);
        if (result.isValid()) {
            view.displayMessage("Content hata diya gaya.");
        } else {
            view.displayMessage(result.getMessage());
        }
    }
}
