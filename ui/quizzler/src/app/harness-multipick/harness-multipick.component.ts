import { Component, signal } from '@angular/core';
import { of } from 'rxjs';
import { MultipickComponent } from '../multipick/multipick.component';
import { QuestionService } from '../services/questionservice';
import { MultiPickQuestion } from '../entities/multipickquestion';
import { QuestionOption } from '../entities/questionoption';
import { MultiPickAnswer, QuestionAnswer, noAnswer } from '../entities/questionanswer';

const QUESTION_ID = 41;

/** The options the harness evaluates against - as many as the question asks for. */
const SOLUTION = [2, 3];

const dummyQuestion = new MultiPickQuestion(
  QUESTION_ID,
  'Which qualities does a microservice architecture improve?',
  'Select the two qualities that benefit most.',
  SOLUTION.length,
  [
    new QuestionOption(1, 'Consistency of data across the whole system.'),
    new QuestionOption(2, 'Independent deployability of the single services.'),
    new QuestionOption(3, 'Scalability of the single services on their own.'),
    new QuestionOption(4, 'End to end latency of a request across services.')
  ]);

/** Serves {@link dummyQuestion} instead of the API, so the harness runs without a backend. */
const stubbedQuestionService = {
  getMultiPickQuestionById: () => of(dummyQuestion)
} as unknown as QuestionService;

@Component({
  selector: 'quizzler-harness-multipick',
  standalone: true,
  imports: [ MultipickComponent ],
  templateUrl: './harness-multipick.component.html',
  styleUrl: './harness-multipick.component.css',
  providers: [{ provide: QuestionService, useValue: stubbedQuestionService }]
})
export class HarnessMultipickComponent {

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
    this.correctAnswer.set(isEvaluated ? new MultiPickAnswer(SOLUTION) : undefined);
    this.log(isEvaluated ? `evaluated against options [${SOLUTION}]` : 'evaluation reset');
  }

  /** The current selection, rendered the way it goes over the wire. */
  public selectedOptions(): string {
    const selected = this.selectedAnswer().toOptionIds();
    return selected.length > 0 ? `[${selected}]` : 'none';
  }

  private log(event: string): void {
    this.emittedEvents.update(events => [...events, `${events.length + 1}. ${event}`]);
  }
}
