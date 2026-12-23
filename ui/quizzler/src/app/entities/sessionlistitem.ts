/** One entry of the trainer's session list (REQ_7). */
export class SessionListItem {
    constructor(
        public publicId: string,
        /** What the page displays for this session, unique among all sessions (REQ_10). */
        public name: string,
        public questionCount: number
    ) { };
}
