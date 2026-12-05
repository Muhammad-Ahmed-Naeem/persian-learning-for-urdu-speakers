package com.persianlearning.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

// overall exercise evaluation result dto for uc12
public class ExerciseResultDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String chapterId;
    private String chapterTitle;
    private double overallScore; // unrounded arithmetic mean score
    private int totalQuestions;
    private int answeredCount;
    private int unansweredCount;

    private List<QuestionResultDTO> questionResults = new ArrayList<>();

    public ExerciseResultDTO() {
    }

    public ExerciseResultDTO(String chapterId, String chapterTitle, double overallScore,
                             int totalQuestions, int answeredCount, int unansweredCount,
                             List<QuestionResultDTO> questionResults) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        this.overallScore = overallScore;
        this.totalQuestions = totalQuestions;
        this.answeredCount = answeredCount;
        this.unansweredCount = unansweredCount;
        if (questionResults != null) {
            this.questionResults = questionResults;
        } else {
            this.questionResults = new ArrayList<>();
        }
    }

    public ExerciseResultDTO(String chapterId, String chapterTitle, int totalQuestions,
                             int answeredCount, int unansweredCount, double overallScore,
                             List<QuestionResultDTO> questionResults) {
        this(chapterId, chapterTitle, overallScore, totalQuestions, answeredCount, unansweredCount, questionResults);
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public String getChapterTitle() {
        return chapterTitle;
    }

    public void setChapterTitle(String chapterTitle) {
        this.chapterTitle = chapterTitle;
    }

    public double getOverallScore() {
        return overallScore;
    }

    public void setOverallScore(double overallScore) {
        this.overallScore = overallScore;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public int getAnsweredCount() {
        return answeredCount;
    }

    public void setAnsweredCount(int answeredCount) {
        this.answeredCount = answeredCount;
    }

    public int getUnansweredCount() {
        return unansweredCount;
    }

    public int getAnsweredQuestions() {
        return answeredCount;
    }

    public int getUnansweredQuestions() {
        return unansweredCount;
    }

    public void setUnansweredCount(int unansweredCount) {
        this.unansweredCount = unansweredCount;
    }

    public List<QuestionResultDTO> getQuestionResults() {
        return questionResults;
    }

    public void setQuestionResults(List<QuestionResultDTO> questionResults) {
        if (questionResults != null) {
            this.questionResults = questionResults;
        } else {
            this.questionResults = new ArrayList<>();
        }
    }

    // single rounded value for score display
    public int getRoundedOverallScore() {
        return (int) Math.round(overallScore);
    }
}
