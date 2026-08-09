import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { QuizAttemptService } from '../services/quiz-attemptservice';
import { NgIf } from '@angular/common';
import { Answer } from '../entities/answer';
import { QuestionAnswer, SinglePickAnswer, noAnswer } from '../entities/questionanswer';

@Component({
  selector: 'quizzler-quiz-attempt-step',
  standalone: true,
  imports: [SinglepickComponent, NgIf],
  templateUrl: './quiz-attempt-step.component.html',
  styleUrl: './quiz-attempt-step.component.css'
})
export class QuizAttemptStepComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private quizAttemptService = inject(QuizAttemptService);

  public sessionId = this.route.snapshot.paramMap.get('sessionId') ?? '';
  public attemptId = this.route.snapshot.paramMap.get('attemptId') ?? '';
  public questionId = signal(Number(this.route.snapshot.paramMap.get('questionId')));

  public selectedAnswer = signal<QuestionAnswer>(noAnswer);
  public correctAnswer = signal<QuestionAnswer | undefined>(undefined);
  public isCorrect = signal(false);
  public isEvaluated = computed(() => this.correctAnswer() !== undefined);
  public isSubmitEnabled = signal(false);

  get buttonClass(): string {
    if(!this.isEvaluated()) {
    return 'btn btn-primary btn-block';
    }

    return this.isCorrect() ?
    'btn btn-secondary btn-block btn-success' :
    'btn btn-primary btn-block btn-danger';
  }

  get buttonLabel(): string {
    if (!this.isEvaluated()) {
      return 'Submit'
    }
    return this.isCorrect() ? '✓ Next' : '✗ Next'
  }

  private questionIds = signal<number[]>([]);

  ngOnInit(): void {
    this.quizAttemptService.getAttempt(this.sessionId, this.attemptId)
      .pipe(catchError(err => {
        console.error(err?.message ?? err);
        this.router.navigate(['/error']);
        return of(undefined);
      }))
      .subscribe(attempt => {
        if (!attempt) {
          return;
        }
        this.questionIds.set(attempt.questionIds);
      });
  }

  public onSubmitEnabled(isEnabled: boolean): void {
    this.isSubmitEnabled.set(isEnabled);
  }

  public submit(): void {
    const selectedOptionIds = this.selectedAnswer().toOptionIds();
    this.quizAttemptService.submitAnswer(this.sessionId, this.attemptId, this.questionId(), selectedOptionIds)
      .pipe(catchError(err => {
        console.error(err?.message ?? err);
        this.router.navigate(['/error']);
        return of(undefined);
      }))
      .subscribe(answer => {
        if (answer) {
          this.correctAnswer.set(this.toCorrectAnswer(answer));
        }
      });
  }

  public onNext(): void {
    const nextQuestionId = this.nextQuestionId();
    if (nextQuestionId === undefined) {
      this.navigateToFinalStep();
      return;
    }
    this.questionId.set(nextQuestionId);
    this.correctAnswer.set(undefined);
    this.isSubmitEnabled.set(false);
    this.isCorrect.set(false);
    this.selectedAnswer.set(noAnswer);
    this.navigateToNextQuestion(nextQuestionId);
  }

  /**
   * The step renders single pick questions only, so the correct option ids delivered by the
   * evaluation always describe a single pick answer.
   * This is a kind of a bridge that will be removed once the step is made question type agnostic.
   */
  private toCorrectAnswer(answer: Answer): QuestionAnswer {
    const [correctOptionId] = answer.correctOptionIds;
    return correctOptionId === undefined ? noAnswer : new SinglePickAnswer(correctOptionId);
  }

  private nextQuestionId(): number | undefined {
    const questionIds = this.questionIds();
    const currentIndex = questionIds.indexOf(this.questionId());
    return currentIndex === -1 ? undefined : questionIds[currentIndex + 1];
  }

  private navigateToNextQuestion(nextQuestionId: number): void{
     this.router.navigate(['/quiz-session', this.sessionId, 'attempt', this.attemptId, 'question', nextQuestionId]);
  }

  private navigateToFinalStep(): void {
    this.router.navigate(['/quiz-session', this.sessionId, 'attempt', this.attemptId]);
  }
}
