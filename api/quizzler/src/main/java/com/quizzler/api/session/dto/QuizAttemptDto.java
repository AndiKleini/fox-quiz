package com.quizzler.api.session.dto;

import java.util.List;

public class QuizAttemptDto {

    private final String attemptId;
    private final String sessionId;
    private final boolean completed;
    private final List<QuestionDescriptorDto> questions;

    public QuizAttemptDto(String attemptId,
                          String sessionId,
                          boolean completed,
                          List<QuestionDescriptorDto> questions) {
        this.attemptId = attemptId;
        this.sessionId = sessionId;
        this.completed = completed;
        this.questions = questions == null ? List.of() : List.copyOf(questions);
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

    public List<QuestionDescriptorDto> getQuestions() {
        return questions;
    }
}
