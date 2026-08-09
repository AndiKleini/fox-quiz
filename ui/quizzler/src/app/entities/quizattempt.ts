import { QuestionDescriptor } from './questiondescriptor';

export class QuizAttempt {
    constructor(
        public attemptId: string,
        public sessionId: string,
        public completed = false,
        public questions: QuestionDescriptor[] = []
    ) { };
}
