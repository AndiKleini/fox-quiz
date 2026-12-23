package com.quizzler.api.session.dto;

/**
 * One entry of the trainer's session list (REQ_7).
 *
 * Also represents a single session, and every session of an import (REQ_11).
 */
public class SessionListItemDto {

    private final String publicId;
    private final String name;
    private final int questionCount;

    public SessionListItemDto(String publicId,
                              String name,
                              int questionCount) {
        this.publicId = publicId;
        this.name = name;
        this.questionCount = questionCount;
    }

    /** The technical identifier — what the quizzer's link carries and what addresses the dashboard. */
    public String getPublicId() {
        return publicId;
    }

    /** The human readable label, unique among all sessions (REQ_10). */
    public String getName() {
        return name;
    }

    /** Number of questions of the session. */
    public int getQuestionCount() {
        return questionCount;
    }
}
