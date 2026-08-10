import { Question } from './question';
import { QuestionOption } from './questionoption';

export class DecisionQuestion extends Question {
    constructor(
        id: number,
        title: string,
        text: string,
        public positiveCategory: string,
        public negativeCategory: string,
        options: QuestionOption[]
    ) {
        super(id, 'DECISION', title, text, options);
    }
}
