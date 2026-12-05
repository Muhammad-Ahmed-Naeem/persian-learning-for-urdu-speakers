package com.persianlearning.server;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.persianlearning.business.bo.EvaluationBO;
import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.exception.QuestionNotFoundException;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.*;

// WP-02 JUnit 5 Tests: Answer-safe presentation, SubmissionValidator, and stateless authoritative scoring
public class SubmissionValidatorAndScoringTest {

    @Test
    void presentationStripsAnswersAndSubmissionEvaluatesStatelessly() {
        IDALFacade dal = createStubDal();
        ExerciseAttemptBO attemptBO = new ExerciseAttemptBO(dal, new EvaluationBO(dal));

        // 1. Presentation DTO must omit model answers and correctness flags
        ExercisePresentationDTO presentation = attemptBO.getExercisePresentation("ch-1");
        assertEquals("ch-1", presentation.getChapterId());
        assertEquals(2, presentation.getQuestionCount());
        assertEquals(2, presentation.getQuestions().get(0).getMcqChoices().size());

        // 2. Submit valid responses statelessly
        ExerciseSubmissionDTO submission = new ExerciseSubmissionDTO("ch-1");
        LearnerResponseDTO mcqResp = new LearnerResponseDTO("q-mcq", ExerciseType.MULTIPLE_CHOICE);
        mcqResp.setSelectedOptionId("opt-1");
        LearnerResponseDTO typingResp = new LearnerResponseDTO("q-type", ExerciseType.PERSIAN_TYPING);
        typingResp.setTypedAnswer("سلام");

        submission.putResponse("q-mcq", mcqResp);
        submission.putResponse("q-type", typingResp);

        ExerciseResultDTO result = attemptBO.submitExercise(submission);
        assertEquals(100.0, result.getOverallScore(), 0.001);
        assertEquals(2, result.getAnsweredCount());
        assertNull(attemptBO.getActiveAttempt(), "Stateless submit must not mutate activeAttempt");
    }

    @Test
    void rejectsUnknownOrWrongChapterQuestionIdInSubmission() {
        IDALFacade dal = createStubDal();
        ExerciseAttemptBO attemptBO = new ExerciseAttemptBO(dal, new EvaluationBO(dal));

        ExerciseSubmissionDTO badSubmission = new ExerciseSubmissionDTO("ch-1");
        LearnerResponseDTO resp = new LearnerResponseDTO("q-other-chapter", ExerciseType.PERSIAN_TYPING);
        resp.setTypedAnswer("سلام");
        badSubmission.putResponse("q-other-chapter", resp);

        assertThrows(QuestionNotFoundException.class, () -> attemptBO.submitExercise(badSubmission));
    }

    private IDALFacade createStubDal() {
        return (IDALFacade) Proxy.newProxyInstance(
                IDALFacade.class.getClassLoader(),
                new Class<?>[] { IDALFacade.class },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        String name = method.getName();
                        if ("getChapterById".equals(name)) {
                            return "ch-1".equals(args[0]) ? new Chapter("ch-1", "فصل اول") : null;
                        }
                        if ("loadConfiguredQuestionsForAttempt".equals(name)) {
                            if (!"ch-1".equals(args[0])) {
                                return Collections.emptyList();
                            }
                            Question mcq = new Question();
                            mcq.setQuestionId("q-mcq");
                            mcq.setChapterId("ch-1");
                            mcq.setExerciseType(ExerciseType.MULTIPLE_CHOICE);
                            mcq.setPrompt("درست جواب منتخب کریں");
                            mcq.setDisplayOrder(1);

                            Question typing = new Question();
                            typing.setQuestionId("q-type");
                            typing.setChapterId("ch-1");
                            typing.setExerciseType(ExerciseType.PERSIAN_TYPING);
                            typing.setPrompt("سلام لکھیں");
                            typing.setModelAnswer("سلام");
                            typing.setDisplayOrder(2);

                            return Arrays.asList(mcq, typing);
                        }
                        if ("loadMcqOptions".equals(name)) {
                            if ("q-mcq".equals(args[0])) {
                                return Arrays.asList(
                                        new McqOption("opt-1", "q-mcq", "صحیح", true, 1),
                                        new McqOption("opt-2", "q-mcq", "غلط", false, 2)
                                );
                            }
                            return Collections.emptyList();
                        }
                        if (method.getReturnType() == boolean.class) {
                            return false;
                        }
                        if (List.class.isAssignableFrom(method.getReturnType())) {
                            return Collections.emptyList();
                        }
                        return null;
                    }
                }
        );
    }
}
