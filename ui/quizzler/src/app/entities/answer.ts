export class Answer {
    constructor(
        public id: number,
        public attemptId: string,
        public questionId: number,
        public selectedOptionIds: number[],
        public correctOptionIds: number[],
        public submittedAt: string
    ) { };
}
