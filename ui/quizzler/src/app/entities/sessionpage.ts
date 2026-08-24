import { SessionListItem } from './sessionlistitem';

/**
 * One slice of the session list. While a search term is given, {@link totalElements} and
 * {@link last} refer to the matching sessions, not to all of them.
 */
export class SessionPage {
    constructor(
        public page: number,
        public size: number,
        public totalElements: number,
        public last: boolean,
        public content: SessionListItem[] = []
    ) { };
}
