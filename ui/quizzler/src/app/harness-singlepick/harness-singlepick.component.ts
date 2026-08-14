import { Component, signal } from '@angular/core';
import { of } from 'rxjs';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { QuestionService } from '../services/questionservice';
import { SinglePickQuestion } from '../entities/singlepickquestion';
import { QuestionOption } from '../entities/questionoption';
import { QuestionAnswer, SinglePickAnswer, noAnswer } from '../entities/questionanswer';

const QUESTION_ID = 40;

/** The option the harness evaluates against. */
const SOLUTION = 3;

const dummyQuestion = new SinglePickQuestion(
  QUESTION_ID,
  'Which statement about layered architectures is right?',
  'Pick the one statement that holds.',
  [
    new QuestionOption(1, 'A layer may only be called by the layer directly above it.'),
    new QuestionOption(2, 'Layers are a runtime concept and always map onto separate processes.'),
    new QuestionOption(3, 'A strict layering forbids a layer to skip the layer below it.'),
    new QuestionOption(4, 'Layering removes the need for interface definitions between layers.')
  ]);

/** Serves {@link dummyQuestion} instead of the API, so the harness runs without a backend. */
const stubbedQuestionService = {
  getSinglePickQuestionById: () => of(dummyQuestion)
} as unknown as QuestionService;

@Component({
  selector: 'quizzler-harness-singlepick',
  standalone: true,
  imports: [ SinglepickComponent ],
  templateUrl: './harness-singlepick.component.html',
  styleUrl: './harness-singlepick.component.css',
  providers: [{ provide: QuestionService, useValue: stubbedQuestionService }]
})
export class HarnessSinglepickComponent {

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
    this.correctAnswer.set(isEvaluated ? new SinglePickAnswer(SOLUTION) : undefined);
    this.log(isEvaluated ? `evaluated against option ${SOLUTION}` : 'evaluation reset');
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
