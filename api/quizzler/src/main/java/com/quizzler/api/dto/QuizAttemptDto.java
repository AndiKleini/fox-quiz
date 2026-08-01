package com.quizzler.api.dto;

import java.util.List;

public class QuizAttemptDto {

    private final String attemptId;
    private final String sessionId;
    private final boolean completed;
    private final List<Long> questionIds;

    public QuizAttemptDto(String attemptId,
                          String sessionId,
                          boolean completed,
                          List<Long> questionIds) {
        this.attemptId = attemptId;
        this.sessionId = sessionId;
        this.completed = completed;
        this.questionIds = questionIds == null ? List.of() : List.copyOf(questionIds);
    }

    public String getAttemptId() {
        return attemptId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public boolean isCompleted() {
        return completed;
    }

    public List<Long> getQuestionIds() {
        return questionIds;
    }
}
