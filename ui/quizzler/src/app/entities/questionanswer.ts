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
