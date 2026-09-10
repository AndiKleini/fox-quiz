package com.quizzler.api.session.dto;

import java.util.ArrayList;
import java.util.List;

public class AnswerSubmissionDto {

    private long questionId;
    private List<Long> selectedOptionIds = new ArrayList<>();

    public AnswerSubmissionDto() {
    }

    public AnswerSubmissionDto(long questionId, List<Long> selectedOptionIds) {
        this.questionId = questionId;
        this.selectedOptionIds = selectedOptionIds == null ? new ArrayList<>() : new ArrayList<>(selectedOptionIds);
    }

    public long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(long questionId) {
        this.questionId = questionId;
    }

    public List<Long> getSelectedOptionIds() {
        return selectedOptionIds;
    }

    public void setSelectedOptionIds(List<Long> selectedOptionIds) {
        this.selectedOptionIds = selectedOptionIds == null ? new ArrayList<>() : new ArrayList<>(selectedOptionIds);
    }
}
