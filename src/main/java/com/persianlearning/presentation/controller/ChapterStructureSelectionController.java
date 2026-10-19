package com.persianlearning.presentation.controller;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.model.Chapter;
import com.persianlearning.presentation.view.ChapterStructureSelectionView;

import java.util.List;
import java.util.Objects;

/** Read-only chapter lookup for the UC-02 entry screen. */
public class ChapterStructureSelectionController {
    private final ChapterBO chapterBO;

    public ChapterStructureSelectionController(ChapterBO chapterBO, ChapterStructureSelectionView view) {
        this.chapterBO = Objects.requireNonNull(chapterBO, "chapterBO");
        Objects.requireNonNull(view, "view").setController(this);
    }

    public List<Chapter> loadChapters() {
        return Objects.requireNonNull(chapterBO.getAllChapters(), "Chapter lookup returned no result");
    }
}
