package com.persianlearning.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// active exercise attempt session dto holding state as learner moves through questions
public class ActiveAttemptDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String chapterId;
    private String chapterTitle;
    private List<QuestionDTO> questions = new ArrayList<>();
    private Map<String, LearnerResponseDTO> responses = new HashMap<>();
    private int currentQuestionIndex;
    private boolean confirmed;

    public ActiveAttemptDTO() {
    }

    public ActiveAttemptDTO(String chapterId, String chapterTitle, List<QuestionDTO> questions) {
        this.chapterId = chapterId;
        this.chapterTitle = chapterTitle;
        if (questions != null) {
            this.questions = questions;
        } else {
            this.questions = new ArrayList<>();
        }
        this.currentQuestionIndex = 0;
        this.confirmed = false;

        // initialize empty response containers for each question
        for (QuestionDTO q : this.questions) {
            this.responses.put(q.getQuestionId(), new LearnerResponseDTO(q.getQuestionId(), q.getExerciseType()));
        }
    }

    public ActiveAttemptDTO(String chapterId, List<String> questionIds) {
        this.chapterId = chapterId;
        this.chapterTitle = "";
        this.questions = new ArrayList<>();
        this.currentQuestionIndex = 0;
        this.confirmed = false;
        if (questionIds != null) {
            for (String qId : questionIds) {
                this.responses.put(qId, new LearnerResponseDTO(qId, null));
            }
        }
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

    public List<QuestionDTO> getQuestions() {
        return questions;
    }

    public void setQuestions(List<QuestionDTO> questions) {
        if (questions != null) {
            this.questions = questions;
        } else {
            this.questions = new ArrayList<>();
        }
    }

    public Map<String, LearnerResponseDTO> getResponses() {
        return responses;
    }

    public void setResponses(Map<String, LearnerResponseDTO> responses) {
        if (responses != null) {
            this.responses = responses;
        } else {
            this.responses = new HashMap<>();
        }
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public void setCurrentQuestionIndex(int currentQuestionIndex) {
        this.currentQuestionIndex = currentQuestionIndex;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    public QuestionDTO getCurrentQuestion() {
        if (questions == null || questions.isEmpty()) {
            return null;
        }
        if (currentQuestionIndex >= 0 && currentQuestionIndex < questions.size()) {
            return questions.get(currentQuestionIndex);
        }
        return null;
    }

    public LearnerResponseDTO getResponseFor(String questionId) {
        if (questionId == null) {
            return null;
        }
        return responses.get(questionId);
    }

    public LearnerResponseDTO getResponse(String questionId) {
        return getResponseFor(questionId);
    }

    public void setResponse(String questionId, LearnerResponseDTO response) {
        if (questionId != null && response != null) {
            this.responses.put(questionId, response);
        }
    }

    public void setSubmissionConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    public boolean isSubmissionConfirmed() {
        return this.confirmed;
    }

    public List<String> getUnansweredQuestionIds() {
        List<String> list = new ArrayList<>();
        for (Map.Entry<String, LearnerResponseDTO> entry : responses.entrySet()) {
            LearnerResponseDTO resp = entry.getValue();
            if (resp == null || !resp.isAnswered()) {
                list.add(entry.getKey());
            }
        }
        return list;
    }

    public boolean hasUnansweredQuestions() {
        for (LearnerResponseDTO resp : responses.values()) {
            if (resp == null || !resp.isAnswered()) {
                return true;
            }
        }
        return false;
    }

    public int getTotalQuestions() {
        if (questions == null) {
            return 0;
        }
        return questions.size();
    }

    // counts how many questions are still unanswered
    public int getUnansweredCount() {
        int unanswered = 0;
        for (QuestionDTO q : questions) {
            LearnerResponseDTO resp = responses.get(q.getQuestionId());
            if (resp == null || !resp.isAnswered()) {
                unanswered++;
            }
        }
        return unanswered;
    }

    public List<Integer> getUnansweredQuestionNumbers() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionDTO q = questions.get(i);
            LearnerResponseDTO resp = responses.get(q.getQuestionId());
            if (resp == null || !resp.isAnswered()) {
                list.add(i + 1);
            }
        }
        return list;
    }
}
