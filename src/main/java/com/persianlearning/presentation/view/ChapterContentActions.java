package com.persianlearning.presentation.view;

import java.util.List;
import com.persianlearning.dto.ChapterComponent;

interface ChapterContentActions {
    List<ChapterComponent> loadConfiguredComponents(String chapterId);
    void showConfiguredComponents(String id);
    void saveContent(String componentId, String content);
    void removeContent(String componentId);
}
