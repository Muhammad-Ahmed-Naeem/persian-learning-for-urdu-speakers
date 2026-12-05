package com.persianlearning.contract.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.persianlearning.business.exception.IncompleteResultException;
import com.persianlearning.business.exception.InvalidScoreException;
import com.persianlearning.business.exception.ResultNotAvailableException;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;

/** Maps an evaluated result into the learner-facing feedback rows. */
public final class ExerciseFeedbackMapper implements ResultMapper<ExerciseResultDTO, List<String[]>> {
    private static final String NO_RESULT =
            "کوئی مکمل نتیجہ موجود نہیں۔ مشق جمع کروائیں، پھر نتائج دوبارہ کھولیں۔ "
                    + "(No completed result is available. Submit the exercise, then open the results again.)";
    private static final String INCOMPLETE =
            "یہ نتیجہ نامکمل ہے، اس لیے اسے مکمل نتیجہ نہیں دکھایا جا سکتا۔ مشق دوبارہ جمع کروائیں۔ "
                    + "(This result is incomplete, so it cannot be shown as a finished attempt. Submit the exercise again.)";
    private static final String BAD_SCORE =
            "اسکور 0 سے 100 کے درمیان نہیں، اس لیے نتیجہ نہیں دکھایا جا سکتا۔ مشق دوبارہ جمع کروائیں۔ "
                    + "(A score is outside 0 to 100, so the result cannot be shown. Submit the exercise again.)";

    // UC-12: FR-RF-01 to FR-RF-06 formatted counts for the result banner
    public String getFormattedSummary(ExerciseResultDTO result) {
        requireDisplayable(result);
        return "کل سوالات: " + urduDigits(result.getTotalQuestions())
                + " | حل شدہ: " + urduDigits(result.getAnsweredCount())
                + " | غیر حل شدہ: " + urduDigits(result.getUnansweredCount());
    }

    // one display rounding rule: one decimal place. Stored scores stay unrounded.
    public static String formatDisplayScore(double score) {
        return String.format(Locale.US, "%.1f", score);
    }

    // table rows: order, type, prompt, learner answer, model answer, score, status, details
    @Override
    public List<String[]> mapResult(ExerciseResultDTO result) {
        requireDisplayable(result);
        List<String[]> rows = new ArrayList<String[]>();
        List<QuestionResultDTO> questions = result.getQuestionResults();
        for (int i = 0; i < questions.size(); i++) {
            QuestionResultDTO question = questions.get(i);
            String[] row = new String[8];
            row[0] = urduDigits(question.getDisplayOrder());
            row[1] = typeLabel(question.getExerciseType());
            row[2] = textOrEmpty(question.getPrompt());
            row[3] = learnerAnswerText(question);
            row[4] = textOrEmpty(question.getModelAnswer());
            row[5] = formatDisplayScore(question.getScore());
            row[6] = statusLabel(question.getStatus());
            row[7] = detailText(question);
            rows.add(row);
        }
        return rows;
    }

    public void requireDisplayable(ExerciseResultDTO result) {
        if (result == null) {
            throw new ResultNotAvailableException("result", NO_RESULT);
        }
        if (result.getQuestionResults() == null) {
            throw new IncompleteResultException("questions", INCOMPLETE);
        }

        List<QuestionResultDTO> questions = result.getQuestionResults();
        if (questions.size() != result.getTotalQuestions()) {
            throw new IncompleteResultException("questions", INCOMPLETE);
        }
        if (result.getAnsweredCount() + result.getUnansweredCount() != result.getTotalQuestions()) {
            throw new IncompleteResultException("questions", INCOMPLETE);
        }
        requireScoreInRange(result.getOverallScore(), "overallScore");

        double sum = 0.0;
        int unanswered = 0;
        for (int i = 0; i < questions.size(); i++) {
            QuestionResultDTO question = questions.get(i);
            if (question == null || question.getQuestionId() == null || question.getStatus() == null) {
                throw new IncompleteResultException("questions", INCOMPLETE);
            }
            requireScoreInRange(question.getScore(), "score");
            sum += question.getScore();
            if (question.getStatus() == QuestionStatus.UNANSWERED) {
                unanswered++;
                if (question.getScore() != 0.0) {
                    throw new InvalidScoreException("score", BAD_SCORE);
                }
            }
            if (question.getStatus() == QuestionStatus.CORRECT && Math.abs(question.getScore() - 100.0) > 0.001) {
                throw new IncompleteResultException("status", INCOMPLETE);
            }
            requireSimilarityLabel(question);
        }
        if (unanswered != result.getUnansweredCount()) {
            throw new IncompleteResultException("questions", INCOMPLETE);
        }
        double mean = questions.isEmpty() ? 0.0 : sum / questions.size();
        if (Math.abs(mean - result.getOverallScore()) > 0.001) {
            throw new IncompleteResultException("overallScore", INCOMPLETE);
        }
    }

    private void requireScoreInRange(double score, String field) {
        if (Double.isNaN(score) || score < 0.0 || score > 100.0) {
            throw new InvalidScoreException(field, BAD_SCORE);
        }
    }

    private void requireSimilarityLabel(QuestionResultDTO question) {
        if (question.getStatus() != QuestionStatus.SIMILARITY_BASED) {
            return;
        }
        String similarityType = question.getSimilarityType();
        if (question.getExerciseType() == ExerciseType.TRANSLATION && "BLEU".equals(similarityType)) {
            return;
        }
        if (question.getExerciseType() == ExerciseType.PERSIAN_TYPING && "LEVENSHTEIN".equals(similarityType)) {
            return;
        }
        throw new IncompleteResultException("similarityType", INCOMPLETE);
    }

    private String learnerAnswerText(QuestionResultDTO question) {
        if (question.getStatus() == QuestionStatus.UNANSWERED) {
            return "";
        }
        return textOrEmpty(question.getLearnerAnswer());
    }

    private String detailText(QuestionResultDTO question) {
        if (question.getStatus() == QuestionStatus.UNANSWERED &&
                (question.getExerciseType() == ExerciseType.TRANSLATION ||
                 question.getExerciseType() == ExerciseType.PERSIAN_TYPING)) {
            return "جواب نہیں دیا، اس لیے صفر نمبر ملے۔";
        }
        if (question.getExerciseType() == ExerciseType.TRANSLATION) {
            return "الفاظ اور ان کی ترتیب ملنے پر نمبر ملے۔";
        }
        if (question.getExerciseType() == ExerciseType.PERSIAN_TYPING) {
            return "حروف میں جتنا کم فرق ہو، اتنے زیادہ نمبر ملتے ہیں۔";
        }
        return statusLabel(question.getStatus());
    }

    private String statusLabel(QuestionStatus status) {
        if (status == QuestionStatus.CORRECT) {
            return "درست";
        }
        if (status == QuestionStatus.PARTIALLY_CORRECT) {
            return "جزوی درست";
        }
        if (status == QuestionStatus.INCORRECT) {
            return "غلط";
        }
        if (status == QuestionStatus.UNANSWERED) {
            return "غیر حل شدہ";
        }
        return "مشابہت";
    }

    private String typeLabel(ExerciseType type) {
        if (type == ExerciseType.MULTIPLE_CHOICE) {
            return "کثیر الانتخاب";
        }
        if (type == ExerciseType.VOCABULARY_MATCHING) {
            return "جوڑی ملانا";
        }
        if (type == ExerciseType.SENTENCE_COMPLETION) {
            return "جملہ مکمل";
        }
        if (type == ExerciseType.TRANSLATION) {
            return "ترجمہ";
        }
        if (type == ExerciseType.PERSIAN_TYPING) {
            return "فارسی ٹائپنگ";
        }
        return "";
    }

    private String textOrEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value;
    }

    private String urduDigits(int value) {
        String western = Integer.toString(value);
        String urdu = "۰۱۲۳۴۵۶۷۸۹";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < western.length(); i++) {
            char ch = western.charAt(i);
            if (ch >= '0' && ch <= '9') {
                out.append(urdu.charAt(ch - '0'));
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }

}
