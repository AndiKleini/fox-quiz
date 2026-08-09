import { Component, computed, effect, inject } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { NgClass } from '@angular/common';
import { QuestionService } from '../services/questionservice';
import { QuestionComponentBase } from '../question/questioncomponent';
import { MultiPickAnswer, QuestionAnswer } from '../entities/questionanswer';

@Component({
  selector: 'quizzler-multipick',
  standalone: true,
  imports: [ NgClass ],
  templateUrl: './multipick.component.html',
  styleUrl: './multipick.component.css'
})
export class MultipickComponent extends QuestionComponentBase {
  private questionService = inject(QuestionService);

  public multiPickQuestion = toSignal(
    toObservable(this.questionId).pipe(
      switchMap(id => this.questionService.getMultiPickQuestionById(id))
    )
  );

  /** Number of options the quizzer has to select, taken from the question. */
  public correctOptionCount = computed(() => this.multiPickQuestion()?.correctOptionCount ?? 0);

  public selectedOptionCount = computed(() => this.selectedAnswer()().size);

  /** The selection is submittable once it holds as many options as the question asks for. */
  public isSelectionComplete = computed(() =>
    this.correctOptionCount() > 0 && this.selectedOptionCount() === this.correctOptionCount());

  constructor() {
    super();
    effect(() => this.isSubmitEnabled.emit(this.isSelectionComplete()));
  }

  public isSelected(optionId: number): boolean {
    return this.selectedAnswer()().contains(optionId);
  }

  /**
   * Options are locked after the evaluation, and unselected options are locked as soon as the
   * required number of options is selected. Deselecting unlocks them again.
   */
  public isLocked(optionId: number): boolean {
    return this.isEvaluated()
      || (!this.isSelected(optionId) && this.selectedOptionCount() >= this.correctOptionCount());
  }

  public toggleOption(optionId: number): void {
    if (this.isLocked(optionId)) {
      return;
    }
    this.selectedAnswer().update(answer => this.toggled(answer, optionId));
  }

  private toggled(answer: QuestionAnswer, optionId: number): MultiPickAnswer {
    return answer instanceof MultiPickAnswer
      ? answer.toggle(optionId)
      : new MultiPickAnswer([optionId]);
  }
}
