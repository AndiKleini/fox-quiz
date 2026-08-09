import {
  Directive,
  InputSignal,
  OutputEmitterRef,
  Signal,
  WritableSignal,
  computed,
  effect,
  input,
  output } from '@angular/core';
import { QuestionAnswer } from '../entities/questionanswer';

/**
 * Contract of a question component rendered by the quiz attempt step.
 *
 * It is question type agnostic: everything type specific about an answer - how many
 * options it holds and how it is compared - is delegated to {@link QuestionAnswer}.
 */
export interface QuestionComponent {

  /** Question to be presented. The component resolves it on its own. */
  readonly questionId: InputSignal<number>;

  /** The solution, provided by the evaluation. `undefined` as long as the question is unanswered. */
  readonly correctAnswer: InputSignal<QuestionAnswer | undefined>;

  /** The quizzer's current selection, owned by the attempt step and written by the component. */
  readonly selectedAnswer: InputSignal<WritableSignal<QuestionAnswer>>;

  /** Whether the selection matches the solution. Only meaningful once evaluated. */
  readonly isCorrect: InputSignal<WritableSignal<boolean>>;

  /** Raised whenever the selection becomes submittable, or stops being submittable. */
  readonly isSubmitEnabled: OutputEmitterRef<boolean>;

  /** Whether the answer has been evaluated already. */
  readonly isEvaluated: Signal<boolean>;
}

/**
 * Base implementation of {@link QuestionComponent}, holding everything that does not
 * depend on the question type. Concrete components contribute the presentation of their
 * options and the rule that decides when a selection is submittable.
 */
@Directive()
export abstract class QuestionComponentBase implements QuestionComponent {

  public questionId = input.required<number>();
  public correctAnswer = input<QuestionAnswer>();
  public selectedAnswer = input.required<WritableSignal<QuestionAnswer>>();
  public isCorrect = input.required<WritableSignal<boolean>>();
  public isSubmitEnabled = output<boolean>();

  public isEvaluated = computed(() => this.correctAnswer() !== undefined);

  constructor() {
    effect(
      () => {
        const correctAnswer = this.correctAnswer();
        if (correctAnswer) {
          this.isCorrect().set(correctAnswer.equals(this.selectedAnswer()()));
        }
      },
      { allowSignalWrites: true });
  }
}
