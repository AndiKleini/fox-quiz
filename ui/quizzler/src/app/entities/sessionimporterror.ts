/** A rule that a session file violates, and where in the file. */
export interface SessionFileViolation {
    /** The line at which the violating element starts, counted from 1. */
    line: number;
    /** The path of the violating element, e.g. `$[0].questions[2]`. */
    location: string;
    rule: string;
}

/** Why a session file could not be imported (REQ_11). */
export class SessionImportError {
    constructor(
        /**
         * - `invalid`: the file violates a rule, nothing was stored;
         * - `name-conflict`: a name belongs to another session, nothing was stored;
         * - `incomplete`: the import failed on the way, a part of it may be stored.
         */
        public reason: 'invalid' | 'name-conflict' | 'incomplete',
        /** Every violation with its position in the file, empty for an incomplete import. */
        public violations: SessionFileViolation[]
    ) { };
}
