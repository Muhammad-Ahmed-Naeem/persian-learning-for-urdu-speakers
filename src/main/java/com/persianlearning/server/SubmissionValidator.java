package com.persianlearning.server;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.Question;

// WP-02: Validates incoming ExerciseSubmissionDTO on the server (AR-RC-10, AR-RC-11)
// Rejects null/blank chapters, empty configured exercises, and unknown/cross-chapter question IDs.
public final class SubmissionValidator {

    private SubmissionValidator() {
    }

    public static void validate(ExerciseSubmissionDTO submission, boolean chapterExists, List<Question> configuredQuestions) {
        if (submission == null || submission.getChapterId() == null || submission.getChapterId().trim().isEmpty()) {
            throw new ChapterNotFoundException("chapterId", "Chapter ID cannot be blank.");
        }
        if (!chapterExists) {
            throw new ChapterNotFoundException("chapterId", "Selected chapter does not exist.");
        }
        if (configuredQuestions == null || configuredQuestions.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "Chapter has no configured questions to evaluate.");
        }

        String chapterId = submission.getChapterId().trim();
        Set<String> validQuestionIds = new HashSet<>();
        for (Question q : configuredQuestions) {
            if (q != null && q.getQuestionId() != null && chapterId.equals(q.getChapterId())) {
                validQuestionIds.add(q.getQuestionId());
            }
        }

        if (validQuestionIds.isEmpty()) {
            throw new EmptyAttemptException("chapterId", "Chapter has no valid configured questions to evaluate.");
        }

        Map<String, LearnerResponseDTO> responses = submission.getResponses();
        if (responses != null) {
            for (String submittedQuestionId : responses.keySet()) {
                if (submittedQuestionId == null || !validQuestionIds.contains(submittedQuestionId)) {
                    throw new QuestionNotFoundException(
                            "questionId",
                            "Submitted question does not belong to this chapter's configured exercise: " + submittedQuestionId
                    );
                }
            }
        }
    }
}
