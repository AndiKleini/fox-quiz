import { QuestionOption } from './questionoption';
import { QuestionType } from './questiontype';

/**
 * Shape of a question as delivered by the API.
 *
 * Responses are plain JSON typed as this class, they are no instances of it. The
 * hierarchy therefore describes data only - `type` is the discriminator, not `instanceof`.
 */
export abstract class Question {
    constructor(
        public id: number,
        public type: QuestionType,
        public title: string,
        public text: string,
        public options: QuestionOption[]
    ) { };
}
