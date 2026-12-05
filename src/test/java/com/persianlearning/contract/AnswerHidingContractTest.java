package com.persianlearning.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.McqChoiceDTO;

public class AnswerHidingContractTest {

    private static final Set<String> FORBIDDEN_ANSWER_NAMES = new HashSet<>(Arrays.asList(
            "iscorrect", "correct", "modelanswer", "modelcompletion", "modeltranslation",
            "alternatives", "alternativecompletions", "alternativetranslations",
            "alternativepersiantypings", "pairs", "matchingpairs"
    ));

    private static final Set<String> FORBIDDEN_SUBMISSION_SCORE_NAMES = new HashSet<>(Arrays.asList(
            "score", "overallscore", "similarityscore", "iscorrect", "correct",
            "modelanswer", "status", "totalquestions", "answeredcount"
    ));

    @Test
    public void mcqChoiceDtoExposesNoCorrectnessFieldsOrMethods() {
        assertNoForbiddenMembers(McqChoiceDTO.class, FORBIDDEN_ANSWER_NAMES);
    }

    @Test
    public void exerciseQuestionAndPresentationDtosExposeNoAnswersOrAlignedPairs() {
        assertNoForbiddenMembers(ExerciseQuestionDTO.class, FORBIDDEN_ANSWER_NAMES);
        assertNoForbiddenMembers(ExercisePresentationDTO.class, FORBIDDEN_ANSWER_NAMES);
    }

    @Test
    public void submissionDtosContainNoClientScoresOrCorrectnessFlags() {
        assertNoForbiddenMembers(ExerciseSubmissionDTO.class, FORBIDDEN_SUBMISSION_SCORE_NAMES);
        assertNoForbiddenMembers(LearnerResponseDTO.class, FORBIDDEN_SUBMISSION_SCORE_NAMES);
    }

    @Test
    public void presentationAndSubmissionCollectionsAreDefensivelyCopied() {
        List<McqChoiceDTO> sourceChoices = new ArrayList<>();
        sourceChoices.add(new McqChoiceDTO("opt-1", "الف", 1));

        ExerciseQuestionDTO q = new ExerciseQuestionDTO("q-1", "ch-1", ExerciseType.MULTIPLE_CHOICE, "Prompt", 1);
        q.setMcqChoices(sourceChoices);
        sourceChoices.clear();
        assertEquals(1, q.getMcqChoices().size());
        assertThrows(UnsupportedOperationException.class, () -> q.getMcqChoices().clear());

        List<ExerciseQuestionDTO> sourceQuestions = new ArrayList<>();
        sourceQuestions.add(q);
        ExercisePresentationDTO pres = new ExercisePresentationDTO("ch-1", "Title", sourceQuestions);
        sourceQuestions.clear();
        assertEquals(1, pres.getQuestionCount());
        assertThrows(UnsupportedOperationException.class, () -> pres.getQuestions().clear());

        Map<String, LearnerResponseDTO> sourceResponses = new HashMap<>();
        sourceResponses.put("q-1", new LearnerResponseDTO("q-1", ExerciseType.MULTIPLE_CHOICE));
        ExerciseSubmissionDTO sub = new ExerciseSubmissionDTO("ch-1", sourceResponses);
        sourceResponses.clear();
        assertEquals(1, sub.getResponses().size());
        assertThrows(UnsupportedOperationException.class, () -> sub.getResponses().clear());
    }

    private void assertNoForbiddenMembers(Class<?> type, Set<String> forbiddenLowerNames) {
        for (Field field : type.getDeclaredFields()) {
            String lower = field.getName().toLowerCase();
            assertFalse(forbiddenLowerNames.contains(lower),
                    type.getSimpleName() + " should not declare field '" + field.getName() + "'");
        }
        for (Method method : type.getDeclaredMethods()) {
            String name = method.getName().toLowerCase();
            String stripped = name.startsWith("get") ? name.substring(3)
                    : (name.startsWith("is") ? name.substring(2) : name);
            assertFalse(forbiddenLowerNames.contains(name) || forbiddenLowerNames.contains(stripped),
                    type.getSimpleName() + " should not expose method '" + method.getName() + "'");
        }
    }
}
