import { Component, signal } from '@angular/core';
import { of } from 'rxjs';
import { DecisionComponent } from '../decision/decision.component';
import { QuestionService } from '../services/questionservice';
import { DecisionQuestion } from '../entities/decisionquestion';
import { QuestionOption } from '../entities/questionoption';
import { DecisionAnswer, QuestionAnswer, noAnswer } from '../entities/questionanswer';

const QUESTION_ID = 42;

/** The options of the positive category - the solution the harness evaluates against. */
const SOLUTION = [1, 3];

const dummyQuestion = new DecisionQuestion(
  QUESTION_ID,
  'Refactoring or Not?',
  'Decide for each of the following changes whether it is a refactoring.',
  'Refactoring',
  'Not a refactoring',
  [
    new QuestionOption(1, 'Extract a method from a long method, behaviour unchanged.'),
    new QuestionOption(2, 'Add a caching layer in front of the repository to speed up reads.'),
    new QuestionOption(3, 'Rename a class so that it matches the domain language.'),
    new QuestionOption(4, 'Introduce a new REST endpoint for bulk imports.')
  ]);

/** Serves {@link dummyQuestion} instead of the API, so the harness runs without a backend. */
const stubbedQuestionService = {
  getDecisionQuestionById: () => of(dummyQuestion)
} as unknown as QuestionService;

@Component({
  selector: 'quizzler-harness-decision',
  standalone: true,
  imports: [ DecisionComponent ],
  templateUrl: './harness-decision.component.html',
  styleUrl: './harness-decision.component.css',
  providers: [{ provide: QuestionService, useValue: stubbedQuestionService }]
})
export class HarnessDecisionComponent {

  public questionId = QUESTION_ID;

  /** Owned by the harness the way the attempt step owns it in the real flow. */
  public selectedAnswer = signal<QuestionAnswer>(noAnswer);
  public isCorrect = signal(false);

  /** `undefined` keeps the question editable - setting it is what evaluation means. */
  public correctAnswer = signal<QuestionAnswer | undefined>(undefined);

  public emittedEvents = signal<string[]>([]);

  public onSubmitEnabled(isEnabled: boolean): void {
    this.log(`isSubmitEnabled: ${isEnabled}`);
  }

  public toggleEvaluation(isEvaluated: boolean): void {
    this.correctAnswer.set(isEvaluated ? solution() : undefined);
    this.log(isEvaluated ? `evaluated against positives [${SOLUTION}]` : 'evaluation reset');
  }

  /** The current selection, rendered the way it goes over the wire. */
  public selectedPositives(): string {
    const positives = this.selectedAnswer().toOptionIds();
    return positives.length > 0 ? `[${positives}]` : 'none';
  }

  private log(event: string): void {
    this.emittedEvents.update(events => [...events, `${events.length + 1}. ${event}`]);
  }
}

function solution(): DecisionAnswer {
  return new DecisionAnswer(SOLUTION.map(optionId => [optionId, 'POSITIVE'] as const));
}
