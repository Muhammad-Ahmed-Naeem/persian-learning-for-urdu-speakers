package com.persianlearning.deploy;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.SentenceCompletionQuestion;
import com.persianlearning.stubs.InMemoryDALFacade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class FunctionalParityTest {

    private static final String SECRET = "SECRET-MODEL";

    @Test
    void allTwelveUseCasesWorkThroughTheRemoteFacade() throws Exception {
        // Arrange
        LearningServerHarness server = LearningServerHarness.start(new AuthoringStore());
        try {
            RemoteBusinessFacade remote = server.lookup();

            // Act
            assertOk(remote.createChapter("سلام"));
            ChapterDTO chapter = find(remote.getAllChapters(), "سلام");
            String chapterId = chapter.getChapterId();
            assertOk(remote.renameChapter(chapterId, "سلام و خوش آمدید", chapter.getVersion()));
            assertTrue(remote.getDeleteWarning(chapterId).length() > 0);

            List<ComponentType> structure = new ArrayList<ComponentType>();
            structure.add(ComponentType.LEARNING_OBJECTIVES);
            structure.add(ComponentType.PERSIAN_DIALOGUE);
            structure.add(ComponentType.GLOSSARY);
            assertOk(remote.configureStructure(chapterId, structure));
            assertFalse(remote.getSupportedComponents().isEmpty());
            ChapterComponentDTO component = remote.getStructureDTO(chapterId).get(0);
            assertOk(remote.saveContent(component.getComponentId(), "متن سلام"));
            assertFalse(remote.getConfiguredComponentDTOs(chapterId).isEmpty());

            assertOk(remote.addGlossaryEntry(chapterId, "سلام", "سلام"));
            GlossaryEntryDTO glossary = remote.getGlossaryEntryDTOs(chapterId).get(0);
            assertOk(remote.updateGlossaryEntry(glossary.getEntryId(), "سلام", "آداب"));

            List<ExerciseType> types = new ArrayList<ExerciseType>();
            types.add(ExerciseType.MULTIPLE_CHOICE);
            types.add(ExerciseType.VOCABULARY_MATCHING);
            types.add(ExerciseType.SENTENCE_COMPLETION);
            types.add(ExerciseType.TRANSLATION);
            types.add(ExerciseType.PERSIAN_TYPING);
            assertOk(remote.saveConfiguredExerciseTypes(chapterId, types));
            assertEquals(5, remote.getSupportedExerciseTypes().size());

            List<McqOptionDTO> options = new ArrayList<McqOptionDTO>();
            options.add(new McqOptionDTO("bad", "غلط", false, 0));
            options.add(new McqOptionDTO("good", "درست", true, 1));
            assertOk(remote.createMcq(chapterId, "گزینه درست", options));

            List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
            pairs.add(new MatchingPairDTO("p1", "کتاب", "book", 0));
            pairs.add(new MatchingPairDTO("p2", "آب", "water", 1));
            assertOk(remote.createMatchingQuestion(chapterId, "جفت بسازید", pairs));

            assertOk(remote.createSentenceCompletion(chapterId, "جمله", "من ___ دارم", SECRET,
                    new ArrayList<AlternativeAnswerDTO>()));
            assertOk(remote.createTranslationQuestion(chapterId, "ترجمه", "book", SECRET,
                    new ArrayList<AlternativeAnswerDTO>()));
            assertOk(remote.createPersianTypingQuestion(chapterId, "تایپ", SECRET,
                    new ArrayList<AlternativeAnswerDTO>()));

            assertFalse(remote.getLearnerChapters().isEmpty());
            assertEquals("سلام و خوش آمدید", remote.getLearnerChapter(chapterId).getTitle());
            assertFalse(remote.getLearnerChapterComponents(chapterId).isEmpty());
            assertEquals("آداب", remote.getLearnerChapterGlossary(chapterId).get(0).getUrduMeaning());
            assertTrue(remote.canAttemptExercise(chapterId));

            ExercisePresentationDTO presentation = remote.getExercisePresentation(chapterId);
            ExerciseResultDTO result = remote.submitExercise(answers(chapterId, presentation));

            // Assert
            assertEquals(5, presentation.getQuestions().size());
            assertFalse(serialized(presentation).contains(SECRET));
            assertEquals(chapterId, result.getChapterId());
            assertEquals(5, result.getTotalQuestions());
            assertTrue(result.getOverallScore() >= 0 && result.getOverallScore() <= 100);
            assertOk(remote.deleteChapter(chapterId, true));
        } finally {
            server.stop();
        }
    }

    private static ExerciseSubmissionDTO answers(String chapterId, ExercisePresentationDTO presentation) {
        ExerciseSubmissionDTO submission = new ExerciseSubmissionDTO(chapterId);
        for (ExerciseQuestionDTO question : presentation.getQuestions()) {
            LearnerResponseDTO response = new LearnerResponseDTO(question.getQuestionId(), question.getExerciseType());
            if (question.getExerciseType() == ExerciseType.MULTIPLE_CHOICE) {
                response.setSelectedOptionId(question.getMcqChoices().get(0).getOptionId());
            } else if (question.getExerciseType() == ExerciseType.VOCABULARY_MATCHING) {
                java.util.Map<String, String> pairs = new java.util.HashMap<String, String>();
                pairs.put(question.getMatchingLeftItems().get(0), question.getMatchingRightChoices().get(0));
                response.setMatchingPairs(pairs);
            } else if (question.getExerciseType() == ExerciseType.SENTENCE_COMPLETION) {
                response.setTypedAnswer(SECRET);
            } else {
                response.setTypedAnswer(SECRET);
            }
            submission.getResponses();
            java.util.Map<String, LearnerResponseDTO> current = new java.util.HashMap<String, LearnerResponseDTO>(submission.getResponses());
            current.put(question.getQuestionId(), response);
            submission.setResponses(current);
        }
        return submission;
    }

    private static void assertOk(ValidationResult result) {
        assertTrue(result != null && result.isValid(), result == null ? "no result" : result.getMessage());
    }

    private static ChapterDTO find(List<ChapterDTO> chapters, String title) {
        for (ChapterDTO chapter : chapters) {
            if (title.equals(chapter.getTitle())) {
                return chapter;
            }
        }
        throw new AssertionError("Missing chapter " + title);
    }

    // The shared in-memory stub does not implement sentence-completion storage.
    private static final class AuthoringStore extends InMemoryDALFacade {
        @Override
        public boolean saveSentenceCompletion(SentenceCompletionQuestion question, boolean creating) {
            if (question.getDisplayOrder() <= 0) {
                question.setDisplayOrder(getQuestionsByChapterId(question.getChapterId()).size() + 1);
            }
            boolean saved = creating ? addQuestion(question) : updateQuestion(question);
            if (saved && question.getAlternatives() != null) {
                for (AlternativeCompletion alternative : question.getAlternatives()) {
                    addCompletion(alternative);
                }
            }
            return saved;
        }
    }

    private static String serialized(Object value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream output = new ObjectOutputStream(bytes);
        output.writeObject(value);
        output.close();
        return new String(bytes.toByteArray(), StandardCharsets.ISO_8859_1);
    }
}
