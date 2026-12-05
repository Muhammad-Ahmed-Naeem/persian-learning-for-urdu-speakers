package com.persianlearning.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExercisePresentationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chapterId;
    private String chapterTitle;
    private ArrayList<ExerciseQuestionDTO> questions = new ArrayList<>();

    public ExercisePresentationDTO() {
    }

    public ExercisePresentationDTO(String chapterId, String chapterTitle, List<ExerciseQuestionDTO> questions) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        setQuestions(questions);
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

    public List<ExerciseQuestionDTO> getQuestions() {
        return Collections.unmodifiableList(questions);
    }

    public void setQuestions(List<ExerciseQuestionDTO> questions) {
        this.questions = (questions != null) ? new ArrayList<>(questions) : new ArrayList<ExerciseQuestionDTO>();
    }

    public int getQuestionCount() {
        return questions.size();
    }
}
