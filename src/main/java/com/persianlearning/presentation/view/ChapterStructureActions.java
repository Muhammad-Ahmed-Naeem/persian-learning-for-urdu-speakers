package com.persianlearning.presentation.view;

import java.util.List;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ComponentType;

interface ChapterStructureActions {
    void showSupportedComponents();
    List<Chapter> getAvailableChapters();
    void loadStructure(String id);
    void saveStructure(String id, List<ComponentType> types);
}
