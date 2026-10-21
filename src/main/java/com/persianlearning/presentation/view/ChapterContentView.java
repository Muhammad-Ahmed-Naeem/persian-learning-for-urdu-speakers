package com.persianlearning.presentation.view;

import com.persianlearning.model.ChapterComponent;
import com.persianlearning.presentation.controller.ChapterContentController;

import java.util.List;

public class ChapterContentView {
    private ChapterContentController controller;

    public void setController(ChapterContentController controller) {
        this.controller = controller;
    }

    public void displayConfiguredComponents(List<ChapterComponent> components) {
        if (components == null || components.isEmpty()) {
            System.out.println("No components configured for this chapter.");
            return;
        }
        
        System.out.println("Configured Components");
        for (ChapterComponent c : components) {
            String contentText = c.getContent();
            if (contentText == null || contentText.isEmpty()) {
                contentText = "(empty)";
            }
            
            System.out.println(c.getOrderIndex() + ". [" + c.getType() + "] " + c.getComponentId()
                    + " | Content: " + contentText);
        }
    }
    
    public void displayMessage(String message) {
    	   System.out.println("[ChapterContentView] " + message);
    	   
    }
}
