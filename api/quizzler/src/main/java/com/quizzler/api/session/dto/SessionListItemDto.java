package com.quizzler.api.session.dto;

/**
 * One entry of the trainer's session list (REQ_7).
 *
 * The <i>label</i> the page displays — the name, or the public id when the session has none —
 * is derived by the client rather than transported, the same way the dashboard derives the
 * state of a question from its figures. What is transported is what the label is made of.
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

    /** The human readable label, {@code null} for a session that has none. */
    public String getName() {
        return name;
    }

    /** Number of questions of the session's specification. */
    public int getQuestionCount() {
        return questionCount;
    }
}
