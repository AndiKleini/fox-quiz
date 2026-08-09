import { Question } from './question';
import { QuestionOption } from './questionoption';

export class SinglePickQuestion extends Question {
    constructor(id: number, title: string, text: string, options: QuestionOption[]) {
        super(id, 'SINGLE_PICK', title, text, options);
    }
}
