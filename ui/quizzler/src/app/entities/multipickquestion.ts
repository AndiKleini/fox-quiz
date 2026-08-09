import { Question } from './question';
import { QuestionOption } from './questionoption';

export class MultiPickQuestion extends Question {
    constructor(
        id: number,
        title: string,
        text: string,
        public correctOptionCount: number,
        options: QuestionOption[]
    ) {
        super(id, 'MULTI_PICK', title, text, options);
    }
}
