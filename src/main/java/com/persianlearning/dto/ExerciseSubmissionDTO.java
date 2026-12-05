package com.persianlearning.dto;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ExerciseSubmissionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chapterId;
    private LinkedHashMap<String, LearnerResponseDTO> responses = new LinkedHashMap<>();

    public ExerciseSubmissionDTO() {
    }

    public ExerciseSubmissionDTO(String chapterId) {
        this.chapterId = chapterId;
    }

    public ExerciseSubmissionDTO(String chapterId, Map<String, LearnerResponseDTO> responses) {
        this.chapterId = chapterId;
        setResponses(responses);
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public Map<String, LearnerResponseDTO> getResponses() {
        return Collections.unmodifiableMap(responses);
    }

    public void setResponses(Map<String, LearnerResponseDTO> responses) {
        this.responses = (responses != null)
                ? new LinkedHashMap<>(responses)
                : new LinkedHashMap<String, LearnerResponseDTO>();
    }

    public void putResponse(String questionId, LearnerResponseDTO response) {
        if (questionId != null && response != null) {
            this.responses.put(questionId, response);
        }
    }

    public LearnerResponseDTO getResponse(String questionId) {
        return (questionId != null) ? responses.get(questionId) : null;
    }
}
