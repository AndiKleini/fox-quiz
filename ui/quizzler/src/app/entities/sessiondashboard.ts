/**
 * Attempt figures of a session, shown at the head of the trainer dashboard (REQ_5).
 *
 * A session nobody has played yet is not an error - all figures are simply zero.
 */
export class SessionDashboard {
    constructor(
        public sessionId: string,
        public startedAttempts: number,
        public finishedAttempts: number,
        public questionCount: number
    ) { };

    /** Attempts still in progress - the difference the API deliberately does not transport. */
    public get unfinishedAttempts(): number {
        return this.startedAttempts - this.finishedAttempts;
    }

    public static getEmptyDashboard(sessionId = ''): SessionDashboard {
        return new SessionDashboard(sessionId, 0, 0, 0);
    }
}
