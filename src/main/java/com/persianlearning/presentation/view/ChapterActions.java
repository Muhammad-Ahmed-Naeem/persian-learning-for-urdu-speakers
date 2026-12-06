package com.persianlearning.presentation.view;

interface ChapterActions {
    void showChapterList();
    void createChapter(String title);
    void openChapter(String id);
    void renameChapter(String id, String title);
    void requestDelete(String id);
    void confirmDelete(String id, boolean confirmed);
}
