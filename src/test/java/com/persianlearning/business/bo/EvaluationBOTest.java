package com.persianlearning.business.bo;

import com.persianlearning.dto.*;
import com.persianlearning.stubs.InMemoryDALFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for EvaluationBO (UC-11 - Evaluation Engine).
 * Covers Section 5.4 MCQ, Section 5.5 Matching, Section 5.6 Sentence Completion,
 * Section 5.7 Translation, Section 5.8 Persian Typing, Unanswered scoring (0),
 * and Section 6.3 unrounded arithmetic mean calculation.
 */
public class EvaluationBOTest {

    private InMemoryDALFacade dalFacade;
    private EvaluationBO evaluationBO;

    private static final String CH_ID = "test-ch-1";
    private static final String CH_TITLE = "فصل اول: آشنایی";

    @BeforeEach
    public void setUp() {
        dalFacade = new InMemoryDALFacade();
        dalFacade.addChapter(new Chapter(CH_ID, CH_TITLE));
        evaluationBO = new EvaluationBO(dalFacade);
    }

    @AfterEach
    public void tearDown() {
        dalFacade.reset();
        dalFacade = null;
        evaluationBO = null;
    }

    // ====================================================
    // 1. Multiple-Choice Evaluation Tests (FR-ME-01 to 03)
    // ====================================================

    @Test
    @DisplayName("FR-ME-02: MCQ correct option receives 100 score")
    public void testEvaluateMultipleChoiceCorrect() {
        String qId = "mcq-1";
        Question q = new Question(qId, CH_ID, ExerciseType.MULTIPLE_CHOICE, "درست جواب منتخب کریں", 1);
        dalFacade.addQuestion(q);
        dalFacade.addOption(new McqOption("opt-1", qId, "کتاب", false, 0));
        dalFacade.addOption(new McqOption("opt-2", qId, "دفتر", true, 1)); // correct

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.MULTIPLE_CHOICE);
        resp.setSelectedOptionId("opt-2");

        QuestionResultDTO res = evaluationBO.evaluateMultipleChoice(q, resp);
        assertEquals(100.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.CORRECT, res.getStatus());
        assertEquals("دفتر", res.getLearnerAnswer());
        assertEquals("دفتر", res.getModelAnswer());
    }

    @Test
    @DisplayName("FR-ME-03: MCQ incorrect option receives 0 score")
    public void testEvaluateMultipleChoiceIncorrect() {
        String qId = "mcq-2";
        Question q = new Question(qId, CH_ID, ExerciseType.MULTIPLE_CHOICE, "درست جواب منتخب کریں", 1);
        dalFacade.addQuestion(q);
        dalFacade.addOption(new McqOption("opt-1", qId, "کتاب", false, 0));
        dalFacade.addOption(new McqOption("opt-2", qId, "دفتر", true, 1));

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.MULTIPLE_CHOICE);
        resp.setSelectedOptionId("opt-1"); // incorrect selection

        QuestionResultDTO res = evaluationBO.evaluateMultipleChoice(q, resp);
        assertEquals(0.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.INCORRECT, res.getStatus());
    }

    @Test
    @DisplayName("FR-ME-03: MCQ unanswered receives 0 score and UNANSWERED status")
    public void testEvaluateMultipleChoiceUnanswered() {
        String qId = "mcq-3";
        Question q = new Question(qId, CH_ID, ExerciseType.MULTIPLE_CHOICE, "درست جواب منتخب کریں", 1);
        dalFacade.addQuestion(q);
        dalFacade.addOption(new McqOption("opt-1", qId, "کتاب", true, 0));

        QuestionResultDTO res = evaluationBO.evaluateMultipleChoice(q, null);
        assertEquals(0.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.UNANSWERED, res.getStatus());
    }

    // =======================================================
    // 2. Vocabulary-Matching Evaluation Tests (FR-VE-01 to 04)
    // =======================================================

    @Test
    @DisplayName("FR-VE-04: Matching all correct pairs yields 100 score")
    public void testEvaluateMatchingAllCorrect() {
        String qId = "match-1";
        Question q = new Question(qId, CH_ID, ExerciseType.VOCABULARY_MATCHING, "الفاظ جوڑیں", 1);
        dalFacade.addQuestion(q);
        dalFacade.addPair(new MatchingPair("p1", qId, "آب", "پانی", 0));
        dalFacade.addPair(new MatchingPair("p2", qId, "نان", "روٹی", 1));

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.VOCABULARY_MATCHING);
        Map<String, String> pairs = new HashMap<>();
        pairs.put("آب", "پانی");
        pairs.put("نان", "روٹی");
        resp.setMatchingPairs(pairs);

        QuestionResultDTO res = evaluationBO.evaluateMatching(q, resp);
        assertEquals(100.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.CORRECT, res.getStatus());
    }

    @Test
    @DisplayName("FR-VE-04: Matching partially correct pairs yields proportional percentage")
    public void testEvaluateMatchingPartial() {
        String qId = "match-2";
        Question q = new Question(qId, CH_ID, ExerciseType.VOCABULARY_MATCHING, "الفاظ جوڑیں", 1);
        dalFacade.addQuestion(q);
        dalFacade.addPair(new MatchingPair("p1", qId, "آب", "پانی", 0));
        dalFacade.addPair(new MatchingPair("p2", qId, "نان", "روٹی", 1));

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.VOCABULARY_MATCHING);
        Map<String, String> pairs = new HashMap<>();
        pairs.put("آب", "پانی");
        pairs.put("نان", "غلط معنی"); // 1 out of 2 correct = 50%
        resp.setMatchingPairs(pairs);

        QuestionResultDTO res = evaluationBO.evaluateMatching(q, resp);
        assertEquals(50.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.PARTIALLY_CORRECT, res.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"0, 0, غیر حل شدہ", "1, 25, جزوی درست", "4, 100, درست"})
    void matchingFeedbackCountsAllFourPairs(int selected, double score, String label) {
        String id = "four-pairs";
        Question q = new Question(id, CH_ID, ExerciseType.VOCABULARY_MATCHING, "الفاظ جوڑیں", 1);
        dalFacade.addQuestion(q);
        Map<String, String> choices = new HashMap<>();
        for (int i = 0; i < 4; i++) {
            dalFacade.addPair(new MatchingPair("p" + i, id, "left" + i, "right" + i, i));
            if (i < selected) choices.put("left" + i, "right" + i);
        }
        LearnerResponseDTO response = new LearnerResponseDTO(id, ExerciseType.VOCABULARY_MATCHING);
        response.setMatchingPairs(choices);
        QuestionResultDTO feedback = evaluationBO.evaluateMatching(q, response);
        assertEquals(score, feedback.getScore(), 0.001);
        int answered = selected == 0 ? 0 : 1;
        ExerciseResultDTO result = new ExerciseResultDTO(CH_ID, CH_TITLE, score, 1,
                answered, 1 - answered, Collections.singletonList(feedback));
        String[] row = new ExerciseResultBO(dalFacade).buildFeedbackRows(result).get(0);
        assertEquals(label, row[6]);
        assertEquals(label, row[7]);
    }

    @ParameterizedTest
    @CsvSource({"آب, آب, 50.0", "نان, آب, 0.0", "آب, نان, 100.0"})
    void matchingScoresTheSelectionOnItsOwnSavedRow(String firstChoice, String secondChoice, double expectedScore) {
        String questionId = "matching-distinct-rows";
        Question question = new Question(questionId, CH_ID, ExerciseType.VOCABULARY_MATCHING, "الفاظ جوڑیں", 1);
        String arabicKafRow = "كتاب";
        String persianKafRow = "کتاب";
        dalFacade.addPair(new MatchingPair("row-1", questionId, arabicKafRow, "آب", 0));
        dalFacade.addPair(new MatchingPair("row-2", questionId, persianKafRow, "نان", 1));

        Map<String, String> selections = new LinkedHashMap<>();
        selections.put(arabicKafRow, firstChoice);
        selections.put(persianKafRow, secondChoice);
        LearnerResponseDTO response = new LearnerResponseDTO(questionId, ExerciseType.VOCABULARY_MATCHING);
        response.setMatchingPairs(selections);

        assertEquals(expectedScore, evaluationBO.evaluateMatching(question, response).getScore(), 0.001);
    }

    @Test
    void matchingKeepsSimilarSavedOptionsDistinct() {
        String questionId = "matching-distinct-options";
        Question question = new Question(questionId, CH_ID, ExerciseType.VOCABULARY_MATCHING, "الفاظ جوڑیں", 1);
        dalFacade.addPair(new MatchingPair("row-1", questionId, "آب", "كتاب", 0));
        dalFacade.addPair(new MatchingPair("row-2", questionId, "نان", "کتاب", 1));

        Map<String, String> selections = new LinkedHashMap<>();
        selections.put("آب", "کتاب");
        selections.put("نان", "كتاب");
        LearnerResponseDTO response = new LearnerResponseDTO(questionId, ExerciseType.VOCABULARY_MATCHING);
        response.setMatchingPairs(selections);

        assertEquals(0.0, evaluationBO.evaluateMatching(question, response).getScore(), 0.001);
    }

    // ==========================================================
    // 3. Sentence-Completion Evaluation Tests (FR-CE-01 to 04)
    // ==========================================================

    @Test
    @DisplayName("FR-CE-02: Sentence completion matching accepted alternative yields 100")
    public void testEvaluateSentenceCompletionAlternativeMatch() {
        String qId = "sc-1";
        Question q = new Question(qId, CH_ID, ExerciseType.SENTENCE_COMPLETION, "خالی جگہ", 1);
        q.setModelAnswer("رفتم");
        dalFacade.addQuestion(q);
        dalFacade.addCompletion(new AlternativeCompletion("alt-1", qId, "مي روم", 0));

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.SENTENCE_COMPLETION);
        resp.setTypedAnswer("می روم"); // matches alternative

        QuestionResultDTO res = evaluationBO.evaluateSentenceCompletion(q, resp);
        assertEquals(100.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.CORRECT, res.getStatus());
        assertEquals("رفتم", res.getModelAnswer());
    }

    // ====================================================
    // 4. Translation Evaluation Tests (FR-TE-01 to 09)
    // ====================================================

    @Test
    @DisplayName("FR-TE-07 & FR-TE-09: Translation evaluation produces similarity-based score")
    public void testEvaluateTranslationSimilarity() {
        String qId = "tr-1";
        Question q = new Question(qId, CH_ID, ExerciseType.TRANSLATION, "ترجمہ", 1);
        q.setModelAnswer("میں یونیورسٹی جاتا ہوں");
        dalFacade.addQuestion(q);

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.TRANSLATION);
        resp.setTypedAnswer("میں یونیورسٹی جاتا ہوں");

        QuestionResultDTO res = evaluationBO.evaluateTranslation(q, resp);
        assertTrue(res.getScore() > 70.0);
        assertEquals(QuestionStatus.SIMILARITY_BASED, res.getStatus());
        assertEquals("BLEU", res.getSimilarityType());
    }

    // ====================================================
    // 5. Persian-Typing Evaluation Tests (FR-PE-01 to 07)
    // ====================================================

    @Test
    @DisplayName("FR-PE-04 & FR-PE-07: Persian typing produces character-similarity score")
    public void testEvaluatePersianTypingSimilarity() {
        String qId = "pt-1";
        Question q = new Question(qId, CH_ID, ExerciseType.PERSIAN_TYPING, "ٹائپ کریں", 1);
        q.setModelAnswer("دانشگاه تهران");
        dalFacade.addQuestion(q);

        LearnerResponseDTO resp = new LearnerResponseDTO(qId, ExerciseType.PERSIAN_TYPING);
        resp.setTypedAnswer("دانشگاه تهران");

        QuestionResultDTO res = evaluationBO.evaluatePersianTyping(q, resp);
        assertEquals(100.0, res.getScore(), 0.001);
        assertEquals(QuestionStatus.SIMILARITY_BASED, res.getStatus());
        assertEquals("LEVENSHTEIN", res.getSimilarityType());
    }

    // ====================================================
    // 6. Overall Arithmetic Mean Calculation (SRS 6.3)
    // ====================================================

    @Test
    @DisplayName("SRS 6.3: Overall exercise score is unrounded arithmetic mean of question scores")
    public void testOverallArithmeticMeanCalculation() {
        // Question 1: MCQ (100)
        String q1Id = "q1";
        Question q1 = new Question(q1Id, CH_ID, ExerciseType.MULTIPLE_CHOICE, "MCQ", 1);
        dalFacade.addQuestion(q1);
        dalFacade.addOption(new McqOption("o1", q1Id, "Correct", true, 0));

        // Question 2: Matching (50)
        String q2Id = "q2";
        Question q2 = new Question(q2Id, CH_ID, ExerciseType.VOCABULARY_MATCHING, "Match", 2);
        dalFacade.addQuestion(q2);
        dalFacade.addPair(new MatchingPair("mp1", q2Id, "A", "1", 0));
        dalFacade.addPair(new MatchingPair("mp2", q2Id, "B", "2", 1));

        // Question 3: Sentence Completion (0 - unanswered)
        String q3Id = "q3";
        Question q3 = new Question(q3Id, CH_ID, ExerciseType.SENTENCE_COMPLETION, "SC", 3);
        q3.setModelAnswer("جواب");
        dalFacade.addQuestion(q3);

        List<Question> questions = Arrays.asList(q1, q2, q3);

        ActiveAttemptDTO attempt = new ActiveAttemptDTO(CH_ID, CH_TITLE, null);
        LearnerResponseDTO r1 = new LearnerResponseDTO(q1Id, ExerciseType.MULTIPLE_CHOICE);
        r1.setSelectedOptionId("o1"); // 100
        attempt.setResponse(q1Id, r1);

        LearnerResponseDTO r2 = new LearnerResponseDTO(q2Id, ExerciseType.VOCABULARY_MATCHING);
        Map<String, String> pairs = new HashMap<>();
        pairs.put("A", "1"); // 1 out of 2 = 50
        r2.setMatchingPairs(pairs);
        attempt.setResponse(q2Id, r2);

        // r3 remains unanswered (0)

        ExerciseResultDTO result = evaluationBO.evaluateAttempt(attempt, questions, CH_TITLE);
        assertEquals(3, result.getTotalQuestions());
        assertEquals(2, result.getAnsweredCount());
        assertEquals(1, result.getUnansweredCount());

        // Arithmetic mean = (100 + 50 + 0) / 3 = 50.0
        assertEquals(50.0, result.getOverallScore(), 0.001);
    }
}
