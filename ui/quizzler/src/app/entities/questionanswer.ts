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

export class MultiPickAnswer extends QuestionAnswer {

    private readonly optionIds: ReadonlySet<number>;

    constructor(optionIds: Iterable<number>) {
        super();
        this.optionIds = new Set(optionIds);
    }

    equals(other: QuestionAnswer): boolean {
        return other instanceof MultiPickAnswer
            && other.optionIds.size === this.optionIds.size
            && [...this.optionIds].every(optionId => other.optionIds.has(optionId));
    }

    contains(optionId: number): boolean {
        return this.optionIds.has(optionId);
    }

    toOptionIds(): number[] {
        return [...this.optionIds];
    }

    toggle(optionId: number): MultiPickAnswer {
        const toggled = new Set(this.optionIds);
        if (!toggled.delete(optionId)) {
            toggled.add(optionId);
        }
        return new MultiPickAnswer(toggled);
    }
}

/** The two categories a decision question offers, named by the question itself. */
export type DecisionCategory = 'POSITIVE' | 'NEGATIVE';

/**
 * Mapping of the options of a decision question onto its two categories.
 *
 * Options that have not been mapped yet are simply absent, which makes the third state of a
 * decision question - undecided - representable without a value of its own.
 */
export class DecisionAnswer extends QuestionAnswer {

    private readonly decisions: ReadonlyMap<number, DecisionCategory>;

    constructor(decisions: Iterable<readonly [number, DecisionCategory]> = []) {
        super();
        this.decisions = new Map(decisions);
    }

    /**
     * Compares the positive categories only. As long as every option is mapped - which
     * submission enforces - that is the whole mapping, and it is all the evaluation result of
     * the backend carries.
     */
    equals(other: QuestionAnswer): boolean {
        if (!(other instanceof DecisionAnswer)) {
            return false;
        }
        const ownPositives = this.toOptionIds();
        return ownPositives.length === other.toOptionIds().length
            && ownPositives.every(optionId => other.contains(optionId));
    }

    /** Whether the option is mapped to the positive category. */
    contains(optionId: number): boolean {
        return this.decisions.get(optionId) === 'POSITIVE';
    }

    /** The options of the positive category - the answer as it goes over the wire. */
    toOptionIds(): number[] {
        return [...this.decisions.entries()]
            .filter(([, category]) => category === 'POSITIVE')
            .map(([optionId]) => optionId);
    }

    categoryOf(optionId: number): DecisionCategory | undefined {
        return this.decisions.get(optionId);
    }

    get mappedOptionCount(): number {
        return this.decisions.size;
    }

    with(optionId: number, category: DecisionCategory): DecisionAnswer {
        const mapped = new Map(this.decisions);
        mapped.set(optionId, category);
        return new DecisionAnswer(mapped);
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
    if (type === 'DECISION') {
        // No option in the positive category is a valid solution of a decision question - it
        // puts every option into the negative one - so this must not collapse into `noAnswer`.
        return new DecisionAnswer(optionIds.map(optionId => [optionId, 'POSITIVE'] as const));
    }
    if (optionIds.length === 0) {
        return noAnswer;
    }
    switch (type) {
        case 'SINGLE_PICK':
            return new SinglePickAnswer(optionIds[0]);
        case 'MULTI_PICK':
            return new MultiPickAnswer(optionIds);
    }
}
