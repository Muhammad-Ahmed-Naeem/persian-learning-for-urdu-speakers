package com.persianlearning.contract.mapper;

import com.persianlearning.dto.ExerciseSubmissionDTO;

// WP-03: use toSubmission(...) on the client to package the learner's local answers into an ExerciseSubmissionDTO.
// WP-02: use fromSubmission(...) on the server to validate and map the submitted responses for EvaluationBO.
public interface SubmissionMapper<AttemptState, EvaluationInput> {

    ExerciseSubmissionDTO toSubmission(AttemptState attemptState);

    EvaluationInput fromSubmission(ExerciseSubmissionDTO submission);
}
