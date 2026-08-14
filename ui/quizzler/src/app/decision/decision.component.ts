import { Component, computed, effect, inject } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { NgClass } from '@angular/common';
import { QuestionService } from '../services/questionservice';
import { QuestionComponentBase } from '../question/questioncomponent';
import { DecisionAnswer, DecisionCategory, QuestionAnswer } from '../entities/questionanswer';
import { DecisionButtonComponent } from "../decision-button/decision-button.component";

/** One of the two choices of a decision question: the internal category and its label. */
interface Category {
  value: DecisionCategory;
  label: string;
}

@Component({
  selector: 'quizzler-decision',
  standalone: true,
  imports: [NgClass, DecisionButtonComponent ],
  templateUrl: './decision.component.html',
  styleUrl: './decision.component.css'
})
export class DecisionComponent extends QuestionComponentBase {
  private questionService = inject(QuestionService);

  public decisionQuestion = toSignal(
    toObservable(this.questionId).pipe(
      switchMap(id => this.questionService.getDecisionQuestionById(id))
    )
  );

  /** The two choices offered for every option, in the order declared by the question. */
  public categories = computed<Category[]>(() => {
    const question = this.decisionQuestion();
    return question
      ? [
          { value: 'POSITIVE', label: question.positiveCategory },
          { value: 'NEGATIVE', label: question.negativeCategory }
        ]
      : [];
  });

  public optionCount = computed(() => this.decisionQuestion()?.options.length ?? 0);

  public mappedOptionCount = computed(() => {
    const answer = this.selectedAnswer()();
    return answer instanceof DecisionAnswer ? answer.mappedOptionCount : 0;
  });

  public unmappedOptionCount = computed(() => this.optionCount() - this.mappedOptionCount());

  public isMappingComplete = computed(() => this.optionCount() > 0 && this.unmappedOptionCount() === 0);

  constructor() {
    super();
    effect(() => this.isSubmitEnabled.emit(this.isMappingComplete()));
  }

  public isMapped(optionId: number): boolean {
    return this.categoryOf(optionId) !== undefined;
  }

  public isMappedTo(optionId: number, category: DecisionCategory): boolean {
    return this.categoryOf(optionId) === category;
  }

  /** The category the option belongs to according to the evaluation. */
  public isCorrectCategory(optionId: number, category: DecisionCategory): boolean {
    return this.correctCategoryOf(optionId) === category;
  }

  /** Whether the quizzer mapped this single option to the right category. */
  public isDecisionCorrect(optionId: number): boolean {
    return this.categoryOf(optionId) === this.correctCategoryOf(optionId);
  }

  public choose(optionId: number, category: DecisionCategory): void {
    if (this.isEvaluated()) {
      return;
    }
    this.selectedAnswer().update(answer => this.mapped(answer, optionId, category));
  }

  private categoryOf(optionId: number): DecisionCategory | undefined {
    const answer = this.selectedAnswer()();
    return answer instanceof DecisionAnswer ? answer.categoryOf(optionId) : undefined;
  }

  private correctCategoryOf(optionId: number): DecisionCategory | undefined {
    const correctAnswer = this.correctAnswer();
    if (!correctAnswer) {
      return undefined;
    }
    return correctAnswer.contains(optionId) ? 'POSITIVE' : 'NEGATIVE';
  }

  private mapped(answer: QuestionAnswer, optionId: number, category: DecisionCategory): DecisionAnswer {
    return answer instanceof DecisionAnswer
      ? answer.with(optionId, category)
      : new DecisionAnswer([[optionId, category]]);
  }
}
