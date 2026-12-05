package com.persianlearning.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.persianlearning.business.exception.ChapterNotFoundException;
import com.persianlearning.business.exception.EmptyAttemptException;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.dto.*;

public class DtoSerializationRoundTripTest {

    @SuppressWarnings("unchecked")
    private <T> T roundTrip(T value) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(value);
        }
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            return (T) ois.readObject();
        }
    }

    @Test
    public void adminDtosPreserveFieldsVersionAndUnicodeRoundTrip() throws Exception {
        ChapterDTO chapter = new ChapterDTO("ch-1", "درس اول: سلام", 3);
        ChapterDTO restoredChapter = roundTrip(chapter);
        assertEquals("ch-1", restoredChapter.getChapterId());
        assertEquals("درس اول: سلام", restoredChapter.getTitle());
        assertEquals(3, restoredChapter.getVersion());

        ChapterComponentDTO component = new ChapterComponentDTO(
                "comp-1", "ch-1", ComponentType.PERSIAN_DIALOGUE, 2, "سلام! حال شما چطور است؟", 5);
        ChapterComponentDTO restoredComp = roundTrip(component);
        assertEquals("comp-1", restoredComp.getComponentId());
        assertEquals(ComponentType.PERSIAN_DIALOGUE, restoredComp.getType());
        assertEquals("سلام! حال شما چطور است؟", restoredComp.getContent());
        assertEquals(5, restoredComp.getVersion());

        GlossaryEntryDTO glossary = new GlossaryEntryDTO("g-1", "ch-1", "کتاب", "کتاب / ریکارڈ", 2);
        GlossaryEntryDTO restoredGlossary = roundTrip(glossary);
        assertEquals("کتاب", restoredGlossary.getPersianWord());
        assertEquals("کتاب / ریکارڈ", restoredGlossary.getUrduMeaning());
        assertEquals(2, restoredGlossary.getVersion());
    }

    @Test
    public void questionDtoWithOptionsPairsAndAlternativesRoundTrips() throws Exception {
        QuestionDTO q = new QuestionDTO("q-1", "ch-1", ExerciseType.TRANSLATION, "ترجمہ کریں", 1);
        q.setVersion(4);
        q.setSourceText("من کتاب می‌خوانم");
        q.setModelAnswer("میں کتاب پڑھتا ہوں");
        q.setOptions(Arrays.asList(new McqOptionDTO("o-1", "درست", true, 1)));
        q.setPairs(Arrays.asList(new MatchingPairDTO("p-1", "آب", "پانی", 1)));
        q.setAlternativeCompletions(Arrays.asList(new AlternativeAnswerDTO("a-1", "نان", 1)));
        q.setAlternativeTranslations(Arrays.asList(new AlternativeAnswerDTO("a-2", "میں کتاب پڑھ رہی ہوں", 1)));
        q.setAlternativePersianTypings(Arrays.asList(new AlternativeAnswerDTO("a-3", "من کتاب میخوانم", 1)));

        QuestionDTO restored = roundTrip(q);
        assertEquals("q-1", restored.getQuestionId());
        assertEquals(4, restored.getVersion());
        assertEquals("من کتاب می‌خوانم", restored.getSourceText());
        assertEquals("میں کتاب پڑھتا ہوں", restored.getModelAnswer());
        assertEquals(1, restored.getOptions().size());
        assertTrue(restored.getOptions().get(0).isCorrect());
        assertEquals("پانی", restored.getPairs().get(0).getRightItem());
        assertEquals("میں کتاب پڑھ رہی ہوں", restored.getAlternativeTranslations().get(0).getAlternativeText());
        assertEquals("من کتاب میخوانم", restored.getAlternativePersianTypings().get(0).getAlternativeText());
    }

    @Test
    public void exercisePresentationAndSubmissionWithNullsAndAllResponseTypesRoundTrip() throws Exception {
        ExerciseQuestionDTO q1 = new ExerciseQuestionDTO("q-1", "ch-1", ExerciseType.MULTIPLE_CHOICE, "سوال ۱", 1);
        q1.setMcqChoices(Arrays.asList(
                new McqChoiceDTO("opt-1", "پانی", 1),
                new McqChoiceDTO("opt-2", "روٹی", 2)));

        ExerciseQuestionDTO q2 = new ExerciseQuestionDTO("q-2", "ch-1", ExerciseType.VOCABULARY_MATCHING, "سوال ۲", 2);
        q2.setMatchingLeftItems(Arrays.asList("آب", "نان"));
        q2.setMatchingRightChoices(Arrays.asList("روٹی", "پانی"));

        ExerciseQuestionDTO q3 = new ExerciseQuestionDTO("q-3", "ch-1", ExerciseType.SENTENCE_COMPLETION, null, 3);
        q3.setIncompleteSentence("من ___ می‌نوشم.");

        ExerciseQuestionDTO q4 = new ExerciseQuestionDTO("q-4", "ch-1", ExerciseType.TRANSLATION, "ترجمہ", 4);
        q4.setSourceText("صبح بخیر");

        ExerciseQuestionDTO q5 = new ExerciseQuestionDTO("q-5", "ch-1", ExerciseType.PERSIAN_TYPING, "فارسی لکھیں", 5);

        ExercisePresentationDTO presentation = new ExercisePresentationDTO(
                "ch-1", "پہلا سبق", Arrays.asList(q1, q2, q3, q4, q5));

        ExercisePresentationDTO restoredPres = roundTrip(presentation);
        assertEquals("ch-1", restoredPres.getChapterId());
        assertEquals("پہلا سبق", restoredPres.getChapterTitle());
        assertEquals(5, restoredPres.getQuestionCount());
        assertNull(restoredPres.getQuestions().get(2).getPrompt());
        assertEquals("من ___ می‌نوشم.", restoredPres.getQuestions().get(2).getIncompleteSentence());
        assertEquals(Arrays.asList("روٹی", "پانی"), restoredPres.getQuestions().get(1).getMatchingRightChoices());

        ExerciseSubmissionDTO submission = new ExerciseSubmissionDTO("ch-1");
        LearnerResponseDTO r1 = new LearnerResponseDTO("q-1", ExerciseType.MULTIPLE_CHOICE);
        r1.setSelectedOptionId("opt-1");
        LearnerResponseDTO r2 = new LearnerResponseDTO("q-2", ExerciseType.VOCABULARY_MATCHING);
        Map<String, String> pairs = new HashMap<>();
        pairs.put("آب", "پانی");
        r2.setMatchingPairs(pairs);
        LearnerResponseDTO r3 = new LearnerResponseDTO("q-4", ExerciseType.TRANSLATION);
        r3.setTypedAnswer("صبح بخیر");
        LearnerResponseDTO rBlank = new LearnerResponseDTO("q-5", ExerciseType.PERSIAN_TYPING);

        submission.putResponse("q-1", r1);
        submission.putResponse("q-2", r2);
        submission.putResponse("q-4", r3);
        submission.putResponse("q-5", rBlank);

        ExerciseSubmissionDTO restoredSub = roundTrip(submission);
        assertEquals("opt-1", restoredSub.getResponse("q-1").getSelectedOptionId());
        assertEquals("پانی", restoredSub.getResponse("q-2").getMatchingPairs().get("آب"));
        assertEquals("صبح بخیر", restoredSub.getResponse("q-4").getTypedAnswer());
        assertFalse(restoredSub.getResponse("q-5").isAnswered());
    }

    @Test
    public void exerciseResultsValidationAndContractExceptionsRoundTrip() throws Exception {
        QuestionResultDTO qr1 = new QuestionResultDTO(
                "q-1", ExerciseType.TRANSLATION, "ترجمہ", 1,
                "صبح بخیر", "صبح بخیر", 100.0, QuestionStatus.SIMILARITY_BASED, "BLEU");
        QuestionResultDTO qr2 = new QuestionResultDTO(
                "q-2", ExerciseType.PERSIAN_TYPING, "ٹائپنگ", 2,
                "", "دوست", 0.0, QuestionStatus.UNANSWERED, "LEVENSHTEIN");

        ExerciseResultDTO result = new ExerciseResultDTO(
                "ch-1", "باب ۱", 50.0, 2, 1, 1, Arrays.asList(qr1, qr2));
        ExerciseResultDTO restoredResult = roundTrip(result);
        assertEquals(50.0, restoredResult.getOverallScore(), 0.0001);
        assertEquals(2, restoredResult.getQuestionResults().size());
        assertEquals("BLEU", restoredResult.getQuestionResults().get(0).getSimilarityType());
        assertEquals(QuestionStatus.UNANSWERED, restoredResult.getQuestionResults().get(1).getStatus());

        ValidationResult err = ValidationResult.error("title", "عنوان خالی نہیں ہو سکتا");
        ValidationResult restoredErr = roundTrip(err);
        assertFalse(restoredErr.isValid());
        assertEquals("title", restoredErr.getField());
        assertEquals("عنوان خالی نہیں ہو سکتا", restoredErr.getMessage());

        ChapterNotFoundException chEx = roundTrip(new ChapterNotFoundException("chapterId", "Chapter missing"));
        assertEquals("Chapter missing", chEx.getMessage());

        EmptyAttemptException emptyEx = roundTrip(new EmptyAttemptException("No questions"));
        assertEquals("No questions", emptyEx.getMessage());

        ConcurrencyConflictException conflictEx = roundTrip(
                new ConcurrencyConflictException("title", "Chapter", "ch-1", 2, 3, "Modified by another admin"));
        assertEquals("ch-1", conflictEx.getEntityId());
        assertEquals(2, conflictEx.getExpectedVersion());
        assertEquals(3, conflictEx.getActualVersion());

        RemoteServiceException srvEx = roundTrip(new RemoteServiceException("VALIDATION_ERROR", "prompt", "Invalid prompt"));
        assertEquals("VALIDATION_ERROR", srvEx.getErrorCode());
        assertEquals("prompt", srvEx.getField());
        assertEquals(0, srvEx.getStackTrace().length);

        RemoteAccessException accessEx = roundTrip(new RemoteAccessException("Connection dropped", null, true));
        assertTrue(accessEx.isOutcomeUnknown());
    }

    @Test
    public void nestedChapterGraphAndEmptyCollectionsRoundTrip() throws Exception {
        Chapter chapter = new Chapter("ch-9", "خالی سبق");
        chapter.getComponents().add(new ChapterComponent("c-1", "ch-9", ComponentType.GRAMMAR_NOTE, 1, "نکتہ"));
        chapter.getGlossaryEntries().add(new GlossaryEntry("g-1", "ch-9", "سلام", "سلامتی"));

        Chapter restored = roundTrip(chapter);
        assertEquals("خالی سبق", restored.getTitle());
        assertEquals(1, restored.getComponents().size());
        assertEquals("نکتہ", restored.getComponents().get(0).getContent());
        assertEquals("سلامتی", restored.getGlossaryEntries().get(0).getUrduMeaning());

        ExercisePresentationDTO emptyPres = roundTrip(
                new ExercisePresentationDTO("ch-empty", "", Collections.<ExerciseQuestionDTO>emptyList()));
        assertEquals(0, emptyPres.getQuestionCount());
    }
}
