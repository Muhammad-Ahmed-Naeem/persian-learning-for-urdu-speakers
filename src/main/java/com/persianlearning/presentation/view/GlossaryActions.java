package com.persianlearning.presentation.view;

interface GlossaryActions {
    void showChapters();
    void showGlossary(String chapterId);
    void viewEntry(String entryId);
    void addEntry(String chapterId, String persian, String urdu);
    void editEntry(String entryId, String persian, String urdu);
    String getDeleteWarning(String entryId);
    void deleteEntry(String entryId, boolean confirmed);
}
