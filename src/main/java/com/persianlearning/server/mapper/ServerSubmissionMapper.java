package com.persianlearning.server.mapper;

import java.util.Collections;
import java.util.Map;

import com.persianlearning.contract.mapper.SubmissionMapper;
import com.persianlearning.dto.ActiveAttemptDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.QuestionDTO;

// WP-02: Maps between ExerciseSubmissionDTO and ActiveAttemptDTO for EvaluationBO (AR-RC-07, AR-SV-06)
public class ServerSubmissionMapper implements SubmissionMapper<ActiveAttemptDTO, ActiveAttemptDTO> {

    @Override
    public ExerciseSubmissionDTO toSubmission(ActiveAttemptDTO attemptState) {
        if (attemptState == null) {
            return new ExerciseSubmissionDTO();
        }
        return new ExerciseSubmissionDTO(attemptState.getChapterId(), attemptState.getResponses());
    }

    @Override
    public ActiveAttemptDTO fromSubmission(ExerciseSubmissionDTO submission) {
        if (submission == null) {
            return new ActiveAttemptDTO("", "", Collections.<QuestionDTO>emptyList());
        }
        ActiveAttemptDTO attempt = new ActiveAttemptDTO(
                submission.getChapterId(),
                "",
                Collections.<QuestionDTO>emptyList()
        );
        Map<String, LearnerResponseDTO> responses = submission.getResponses();
        if (responses != null) {
            for (Map.Entry<String, LearnerResponseDTO> entry : responses.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    attempt.setResponse(entry.getKey(), entry.getValue());
                }
            }
        }
        return attempt;
    }
}
