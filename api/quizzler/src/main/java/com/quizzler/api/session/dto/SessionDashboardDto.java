package com.quizzler.api.session.dto;

/**
 * Session level figures of the trainer dashboard (REQ_5).
 *
 * The dashboard is read-only and exists for a session without any attempt as well — in that
 * case both attempt figures are zero and only {@code questionCount} is non-zero.
 */
public class SessionDashboardDto {

    private final String sessionId;
    private final long startedAttempts;
    private final long finishedAttempts;
    private final int questionCount;
    public SessionDashboardDto(String sessionId,
                               long startedAttempts,
                               long finishedAttempts,
                               int questionCount) {
        this.sessionId = sessionId;
        this.startedAttempts = startedAttempts;
        this.finishedAttempts = finishedAttempts;
        this.questionCount = questionCount;
    }

    public String getSessionId() {
        return sessionId;
    }

    /** Every attempt created for the session counts as started; there is no separate start action. */
    public long getStartedAttempts() {
        return startedAttempts;
    }

    /**
     * Attempts in which every question of the session's specification has been answered — the
     * same rule {@code QuizAttemptDto.completed} reports for a single attempt.
     */
    public long getFinishedAttempts() {
        return finishedAttempts;
    }

    /** Number of questions of the session's specification, i.e. the size of the question list. */
    public int getQuestionCount() {
        return questionCount;
    }
}
