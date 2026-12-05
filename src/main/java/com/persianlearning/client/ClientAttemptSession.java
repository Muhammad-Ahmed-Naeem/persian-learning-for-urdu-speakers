package com.persianlearning.client;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One learner's in-memory answers for a single exercise presentation. */
public final class ClientAttemptSession {
    private final ExercisePresentationDTO presentation;
    private final Map<String, LearnerResponseDTO> responses = new HashMap<>();

    public ClientAttemptSession(String chapterId, ExercisePresentationDTO presentation) {
        if (presentation == null || !chapterId.equals(presentation.getChapterId())
                || presentation.getQuestions().isEmpty()) {
            throw new IllegalArgumentException("No exercise presentation for the selected chapter.");
        }
        Set<String> ids = new HashSet<>();
        for (ExerciseQuestionDTO question : presentation.getQuestions()) {
            if (question == null || question.getQuestionId() == null || !ids.add(question.getQuestionId())
                    || question.getExerciseType() == null) {
                throw new IllegalArgumentException("The presentation contains an invalid question.");
            }
            if ((question.getExerciseType() == ExerciseType.MULTIPLE_CHOICE && question.getMcqChoices().isEmpty())
                    || (question.getExerciseType() == ExerciseType.VOCABULARY_MATCHING
                    && (question.getMatchingLeftItems().isEmpty() || question.getMatchingRightChoices().isEmpty()))) {
                throw new IllegalArgumentException("Question choices are missing.");
            }
        }
        this.presentation = presentation;
    }

    public ExercisePresentationDTO getPresentation() {
        return presentation;
    }

    public void record(LearnerResponseDTO response) {
        responses.put(response.getQuestionId(), response);
    }

    public LearnerResponseDTO getResponse(String questionId) {
        return responses.get(questionId);
    }

    public ExerciseSubmissionDTO submission() {
        return new ExerciseSubmissionDTO(presentation.getChapterId(), responses);
    }

    public List<Integer> unansweredNumbers() {
        List<Integer> numbers = new ArrayList<>();
        List<ExerciseQuestionDTO> questions = presentation.getQuestions();
        for (int i = 0; i < questions.size(); i++) {
            LearnerResponseDTO response = getResponse(questions.get(i).getQuestionId());
            if (response == null || !response.isAnswered()) numbers.add(i + 1);
        }
        return numbers;
    }

    public boolean hasAnswers() {
        return responses.values().stream().anyMatch(LearnerResponseDTO::isAnswered);
    }
}
