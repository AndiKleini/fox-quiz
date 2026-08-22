import { DashboardQuestion } from './dashboardquestion';

/**
 * One slice of the dashboard's question list. The order is the one of the session's
 * specification and stays stable across loads, so slices can simply be appended.
 */
export class DashboardQuestionPage {
    constructor(
        public page: number,
        public size: number,
        public totalElements: number,
        public last: boolean,
        public content: DashboardQuestion[] = []
    ) { };
}
