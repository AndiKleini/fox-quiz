import { QuestionType } from './questiontype';

export abstract class QuestionAnswer {

    abstract equals(other: QuestionAnswer): boolean;

    abstract contains(optionId: number): boolean;

    abstract toOptionIds(): number[];

    get size(): number {
        return this.toOptionIds().length;
    }
}

export class SinglePickAnswer extends QuestionAnswer {

    constructor(public readonly optionId: number) {
        super();
    }

    equals(other: QuestionAnswer): boolean {
        return other instanceof SinglePickAnswer && other.optionId === this.optionId;
    }

    contains(optionId: number): boolean {
        return this.optionId === optionId;
    }

    toOptionIds(): number[] {
        return [this.optionId];
    }
}

export class NoAnswer extends QuestionAnswer {

    equals(other: QuestionAnswer): boolean {
        return other instanceof NoAnswer;
    }

    contains(): boolean {
        return false;
    }

    toOptionIds(): number[] {
        return [];
    }
}

export const noAnswer = new NoAnswer();

export function answerOf(type: QuestionType, optionIds: number[]): QuestionAnswer {
    if (optionIds.length === 0) {
        return noAnswer;
    }
    switch (type) {
        case 'SINGLE_PICK':
            return new SinglePickAnswer(optionIds[0]);
        case 'MULTI_PICK':
            throw new Error('Multi pick answers are not supported yet');
    }
}
