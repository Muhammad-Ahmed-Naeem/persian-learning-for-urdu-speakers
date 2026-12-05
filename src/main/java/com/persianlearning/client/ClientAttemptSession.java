package com.persianlearning.client;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.McqChoiceDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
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
        if (blank(chapterId) || presentation == null || !chapterId.equals(presentation.getChapterId())
                || presentation.getQuestions().isEmpty()) {
            throw new IllegalArgumentException("No exercise presentation for the selected chapter.");
        }
        Set<String> ids = new HashSet<>();
        for (ExerciseQuestionDTO question : presentation.getQuestions()) {
            if (question == null || !chapterId.equals(question.getChapterId()) || blank(question.getQuestionId())
                    || !ids.add(question.getQuestionId()) || question.getExerciseType() == null || blank(question.getPrompt())) {
                throw new IllegalArgumentException("The presentation contains an invalid question.");
            }
            validateQuestionInputs(question);
        }
        this.presentation = presentation;
    }

    private static void validateQuestionInputs(ExerciseQuestionDTO question) {
        switch (question.getExerciseType()) {
            case MULTIPLE_CHOICE:
                List<McqChoiceDTO> choices = question.getMcqChoices();
                if (choices.size() < 2) throw new IllegalArgumentException("Multiple-choice options are missing.");
                Set<String> optionIds = new HashSet<>();
                for (McqChoiceDTO choice : choices) {
                    if (choice == null || blank(choice.getOptionId()) || blank(choice.getOptionText())
                            || !optionIds.add(choice.getOptionId())) {
                        throw new IllegalArgumentException("A multiple-choice option is incomplete or ambiguous.");
                    }
                }
                break;
            case VOCABULARY_MATCHING:
                List<String> left = question.getMatchingLeftItems();
                List<String> right = question.getMatchingRightChoices();
                if (left.size() < 2 || left.size() != right.size() || new HashSet<>(left).size() != left.size()
                        || new HashSet<>(right).size() != right.size() || left.stream().anyMatch(ClientAttemptSession::blank)
                        || right.stream().anyMatch(ClientAttemptSession::blank)) {
                    throw new IllegalArgumentException("The matching exercise has incomplete or ambiguous choices.");
                }
                break;
            case SENTENCE_COMPLETION:
                if (blank(question.getIncompleteSentence())) throw new IllegalArgumentException("The sentence is missing.");
                break;
            case TRANSLATION:
                if (blank(question.getSourceText())) throw new IllegalArgumentException("The translation source is missing.");
                break;
            case PERSIAN_TYPING:
                break;
        }
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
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

    public boolean matchesResult(ExerciseResultDTO result) {
        if (result == null || !presentation.getChapterId().equals(result.getChapterId())
                || result.getQuestionResults() == null || !validPercentage(result.getOverallScore())
                || result.getTotalQuestions() != presentation.getQuestions().size()) return false;
        Map<String, ExerciseType> expected = new HashMap<>();
        for (ExerciseQuestionDTO question : presentation.getQuestions()) {
            expected.put(question.getQuestionId(), question.getExerciseType());
        }
        int unanswered = 0;
        for (QuestionResultDTO row : result.getQuestionResults()) {
            if (row == null || row.getExerciseType() == null || row.getStatus() == null || !validPercentage(row.getScore())
                    || expected.remove(row.getQuestionId()) != row.getExerciseType()) return false;
            if (row.getStatus() == QuestionStatus.UNANSWERED) unanswered++;
        }
        return expected.isEmpty() && result.getUnansweredCount() == unanswered
                && result.getAnsweredCount() == result.getTotalQuestions() - unanswered;
    }

    private static boolean validPercentage(double score) {
        return score >= 0 && score <= 100;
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
