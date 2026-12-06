package com.persianlearning.deploy;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;
import com.persianlearning.stubs.InMemoryDALFacade;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("integration")
class ScoreParityTest {

    @Test
    void localAndRemoteScoresMatchForEveryQuestionKind() throws Exception {
        // Arrange
        InMemoryDALFacade store = new InMemoryDALFacade();
        LearningServerHarness server = LearningServerHarness.start(store);
        try {
            // Act
            ExerciseResultDTO[] mcq = compare(server, mcqSubmission(store, true));
            ExerciseResultDTO[] matching = compare(server, matchingSubmission(store, true));
            ExerciseResultDTO[] sentence = compare(server, textSubmission(store, ExerciseType.SENTENCE_COMPLETION, "کتاب", "کتاب"));
            ExerciseResultDTO[] translation = compare(server, textSubmission(store, ExerciseType.TRANSLATION, "کتاب", "کتاب"));
            ExerciseResultDTO[] typing = compare(server, textSubmission(store, ExerciseType.PERSIAN_TYPING, "سلام", "سلام"));
            ExerciseResultDTO[] unanswered = compare(server, textSubmission(store, ExerciseType.PERSIAN_TYPING, "سلام", ""));
            ExerciseResultDTO[] mixed = compare(server, mixedSubmission(store));

            // Assert
            assertSameScores(mcq[0], mcq[1]);
            assertEquals(100.0, mcq[1].getOverallScore(), 0.001);
            assertSameScores(matching[0], matching[1]);
            assertEquals(100.0, matching[1].getOverallScore(), 0.001);
            assertSameScores(sentence[0], sentence[1]);
            assertEquals(100.0, sentence[1].getOverallScore(), 0.001);
            assertSameScores(translation[0], translation[1]);
            assertEquals(100.0, translation[1].getOverallScore(), 0.001);
            assertSameScores(typing[0], typing[1]);
            assertEquals(100.0, typing[1].getOverallScore(), 0.001);
            assertSameScores(unanswered[0], unanswered[1]);
            assertEquals(0.0, unanswered[1].getOverallScore(), 0.001);
            assertEquals(QuestionStatus.UNANSWERED, unanswered[1].getQuestionResults().get(0).getStatus());
            assertSameScores(mixed[0], mixed[1]);
            assertEquals(50.0, mixed[1].getOverallScore(), 0.001);
        } finally {
            server.stop();
        }
    }

    private static ExerciseResultDTO[] compare(LearningServerHarness server, ExerciseSubmissionDTO submission) throws Exception {
        ExerciseResultDTO local = server.localFacade().submitExercise(submission);
        ExerciseResultDTO remote = server.lookup().submitExercise(submission);
        return new ExerciseResultDTO[] { local, remote };
    }

    private static void assertSameScores(ExerciseResultDTO local, ExerciseResultDTO remote) {
        assertEquals(local.getOverallScore(), remote.getOverallScore(), 0.0001);
        assertEquals(local.getQuestionResults().size(), remote.getQuestionResults().size());
        for (QuestionResultDTO left : local.getQuestionResults()) {
            QuestionResultDTO right = find(remote, left.getQuestionId());
            assertEquals(left.getScore(), right.getScore(), 0.0001);
            assertEquals(left.getStatus(), right.getStatus());
        }
    }

    private static QuestionResultDTO find(ExerciseResultDTO result, String questionId) {
        for (QuestionResultDTO row : result.getQuestionResults()) {
            if (questionId.equals(row.getQuestionId())) {
                return row;
            }
        }
        throw new AssertionError("Missing question score " + questionId);
    }

    private static ExerciseSubmissionDTO mcqSubmission(InMemoryDALFacade store, boolean correct) {
        String chapterId = "score-mcq";
        addChapter(store, chapterId, ExerciseType.MULTIPLE_CHOICE);
        Question question = new Question("score-mcq-q", chapterId, ExerciseType.MULTIPLE_CHOICE, "گزینه", 1);
        store.addQuestion(question);
        store.addOption(new McqOption("yes", question.getQuestionId(), "درست", true, 0));
        store.addOption(new McqOption("no", question.getQuestionId(), "غلط", false, 1));
        LearnerResponseDTO response = new LearnerResponseDTO(question.getQuestionId(), ExerciseType.MULTIPLE_CHOICE);
        response.setSelectedOptionId(correct ? "yes" : "no");
        return submission(chapterId, response);
    }

    private static ExerciseSubmissionDTO matchingSubmission(InMemoryDALFacade store, boolean correct) {
        String chapterId = "score-match";
        addChapter(store, chapterId, ExerciseType.VOCABULARY_MATCHING);
        Question question = new Question("score-match-q", chapterId, ExerciseType.VOCABULARY_MATCHING, "جفت", 1);
        store.addQuestion(question);
        store.addPair(new MatchingPair("p1", question.getQuestionId(), "کتاب", "book", 0));
        store.addPair(new MatchingPair("p2", question.getQuestionId(), "آب", "water", 1));
        LearnerResponseDTO response = new LearnerResponseDTO(question.getQuestionId(), ExerciseType.VOCABULARY_MATCHING);
        Map<String, String> pairs = new HashMap<String, String>();
        pairs.put("کتاب", correct ? "book" : "water");
        pairs.put("آب", correct ? "water" : "book");
        response.setMatchingPairs(pairs);
        return submission(chapterId, response);
    }

    private static ExerciseSubmissionDTO textSubmission(InMemoryDALFacade store, ExerciseType type, String model, String typed) {
        String chapterId = "score-" + type.name();
        addChapter(store, chapterId, type);
        Question question = new Question(chapterId + "-q", chapterId, type, "سوال", 1);
        if (type == ExerciseType.SENTENCE_COMPLETION) {
            question.setIncompleteSentence("من ___ دارم");
        }
        if (type == ExerciseType.TRANSLATION) {
            question.setSourceText("book");
        }
        question.setModelAnswer(model);
        store.addQuestion(question);
        LearnerResponseDTO response = new LearnerResponseDTO(question.getQuestionId(), type);
        if (typed != null && !typed.isEmpty()) {
            response.setTypedAnswer(typed);
        }
        return submission(chapterId, response);
    }

    private static ExerciseSubmissionDTO mixedSubmission(InMemoryDALFacade store) {
        String chapterId = "score-mixed";
        store.addChapter(new Chapter(chapterId, chapterId));
        java.util.List<ExerciseType> types = new java.util.ArrayList<ExerciseType>();
        types.add(ExerciseType.MULTIPLE_CHOICE);
        types.add(ExerciseType.PERSIAN_TYPING);
        store.saveConfiguredTypes(chapterId, types);
        Question mcq = new Question("mixed-mcq", chapterId, ExerciseType.MULTIPLE_CHOICE, "گزینه", 1);
        store.addQuestion(mcq);
        store.addOption(new McqOption("yes", mcq.getQuestionId(), "درست", true, 0));
        store.addOption(new McqOption("no", mcq.getQuestionId(), "غلط", false, 1));
        Question typing = new Question("mixed-type", chapterId, ExerciseType.PERSIAN_TYPING, "تایپ", 2);
        typing.setModelAnswer("سلام");
        store.addQuestion(typing);
        LearnerResponseDTO answered = new LearnerResponseDTO(mcq.getQuestionId(), ExerciseType.MULTIPLE_CHOICE);
        answered.setSelectedOptionId("yes");
        Map<String, LearnerResponseDTO> responses = new HashMap<String, LearnerResponseDTO>();
        responses.put(answered.getQuestionId(), answered);
        return new ExerciseSubmissionDTO(chapterId, responses);
    }

    private static void addChapter(InMemoryDALFacade store, String chapterId, ExerciseType type) {
        store.addChapter(new Chapter(chapterId, chapterId));
        store.saveConfiguredTypes(chapterId, Collections.singletonList(type));
    }

    private static ExerciseSubmissionDTO submission(String chapterId, LearnerResponseDTO response) {
        Map<String, LearnerResponseDTO> responses = new HashMap<String, LearnerResponseDTO>();
        if (response.getTypedAnswer() != null || response.getSelectedOptionId() != null
                || (response.getMatchingPairs() != null && !response.getMatchingPairs().isEmpty())) {
            responses.put(response.getQuestionId(), response);
        }
        return new ExerciseSubmissionDTO(chapterId, responses);
    }
}
