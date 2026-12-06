package com.persianlearning.presentation.view;

import java.util.List;

import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.presentation.view.ChapterContentView;

/**
 * @deprecated Retained strictly as a legacy adapter for backward compatibility
 * with existing unit and integration test suites. The active application uses
 * {@link com.persianlearning.business.facade.IBusinessFacade} as the single entry
 * point from the Presentation Layer into the Business Logic Layer.
 */
@Deprecated
public class ChapterContentController implements ChapterContentActions {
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
            view.displayMessage("Content removed.");
        } else {
            view.displayMessage(result.getMessage());
        }
    }
}
