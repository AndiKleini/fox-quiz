/**
 * One entry of the trainer's session list (REQ_7).
 *
 * The label is derived here rather than delivered by the API, the same way the dashboard
 * derives the state of a question from its figures: a session without a name is shown - and
 * ordered and searched - under its public id, so that no session becomes unreachable through
 * a missing name.
 */
export class SessionListItem {
    constructor(
        public publicId: string,
        public name: string | undefined,
        public questionCount: number
    ) { };

    /** What the page displays for this session: its name, or its public id when it has none. */
    public get label(): string {
        return this.name ?? this.publicId;
    }

    /** Whether the session is listed under its public id for want of a name. */
    public get isUnnamed(): boolean {
        return this.name === undefined;
    }
}
