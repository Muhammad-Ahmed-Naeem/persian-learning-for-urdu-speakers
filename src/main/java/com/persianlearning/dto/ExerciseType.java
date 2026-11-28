package com.persianlearning.dto;

public enum ExerciseType {
    MULTIPLE_CHOICE("Multiple Choice"),
    VOCABULARY_MATCHING("Vocabulary Matching"),
    SENTENCE_COMPLETION("Sentence Completion"),
    TRANSLATION("Translation"),
    PERSIAN_TYPING("Persian Typing");

    private final String displayName;

    ExerciseType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ExerciseType fromString(String text) {
        if (text == null) return null;
        for (ExerciseType type : values()) {
            if (type.name().equalsIgnoreCase(text.trim()) || type.displayName.equalsIgnoreCase(text.trim())) {
                return type;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
