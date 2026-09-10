package com.quizzler.api.session.dto;

import java.time.Instant;
import java.util.List;

public class AnswerDto {

    private final Long id;
    private final String attemptId;
    private final long questionId;
    private final List<Long> selectedOptionIds;
    private final List<Long> correctOptionIds;
    private final Instant submittedAt;

    public AnswerDto(Long id,
                     String attemptId,
                     long questionId,
                     List<Long> selectedOptionIds,
                     List<Long> correctOptionIds,
                     Instant submittedAt) {
        this.id = id;
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.selectedOptionIds = selectedOptionIds == null ? List.of() : List.copyOf(selectedOptionIds);
        this.correctOptionIds = correctOptionIds == null ? List.of() : List.copyOf(correctOptionIds);
        this.submittedAt = submittedAt;
    }

    public Long getId() {
        return id;
    }

    public String getAttemptId() {
        return attemptId;
    }

    public long getQuestionId() {
        return questionId;
    }

    public List<Long> getSelectedOptionIds() {
        return selectedOptionIds;
    }

    public List<Long> getCorrectOptionIds() {
        return correctOptionIds;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
