import { QuestionType } from './questiontype';

/** How often one option was picked, and whether picking it is part of the solution. */
export class DashboardOption {
    constructor(
        public optionId: number,
        public text: string,
        public correct: boolean,
        public pickedCount: number
    ) { };
}

/**
 * One entry of the dashboard's question list: the question and the figures of the answers
 * submitted for it (REQ_5).
 *
 * The three states of an entry are derived from the figures rather than delivered by the
 * API - unanswered when nobody reached the question, marked as soon as one answer was
 * incorrect, and unmarked otherwise.
 */
export class DashboardQuestion {
    constructor(
        public questionId: number,
        public position: number,
        public title: string,
        public text: string,
        public type: QuestionType,
        public answerCount: number,
        public correctCount: number,
        public incorrectCount: number,
        public options: DashboardOption[] = [],
        public positiveCategory?: string,
        public negativeCategory?: string
    ) { };

    /** No quizzer has reached this question yet. */
    public get isUnanswered(): boolean {
        return this.answerCount === 0;
    }

    /** At least one submitted answer was incorrect - the trainer's entry point for repeating. */
    public get isMarked(): boolean {
        return this.incorrectCount > 0;
    }

    /**
     * Share of the counted answers that picked the option, in percent. The denominator is the
     * number of answers submitted for this question, never the number of attempts.
     */
    public shareOf(option: DashboardOption): number {
        return this.answerCount === 0 ? 0 : Math.round((option.pickedCount / this.answerCount) * 100);
    }

    /**
     * What picking an option means: for a decision question the first category named by the
     * question itself, for the other types a plain selection.
     */
    public get pickedLabel(): string {
        return this.positiveCategory ?? 'gewählt';
    }

    /** The counterpart of {@link pickedLabel}, only named for a decision question. */
    public get notPickedLabel(): string {
        return this.negativeCategory ?? 'nicht gewählt';
    }
}
