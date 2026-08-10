import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { MultipickComponent } from '../multipick/multipick.component';
import { DecisionComponent } from '../decision/decision.component';
import { QuizAttemptService } from '../services/quiz-attemptservice';
import { QuestionAnswer, answerOf, noAnswer } from '../entities/questionanswer';
import { QuestionDescriptor } from '../entities/questiondescriptor';

@Component({
  selector: 'quizzler-quiz-attempt-step',
  standalone: true,
  imports: [SinglepickComponent, MultipickComponent, DecisionComponent],
  templateUrl: './quiz-attempt-step.component.html',
  styleUrl: './quiz-attempt-step.component.css'
})
export class QuizAttemptStepComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private quizAttemptService = inject(QuizAttemptService);
  private questions = signal<QuestionDescriptor[]>([]);

  public sessionId = this.route.snapshot.paramMap.get('sessionId') ?? '';
  public attemptId = this.route.snapshot.paramMap.get('attemptId') ?? '';
  public questionId = signal(Number(this.route.snapshot.paramMap.get('questionId')));

  public selectedAnswer = signal<QuestionAnswer>(noAnswer);
  public correctAnswer = signal<QuestionAnswer | undefined>(undefined);
  public isCorrect = signal(false);
  public isEvaluated = computed(() => this.correctAnswer() !== undefined);
  public isSubmitEnabled = signal(false);
  public currentQuestionType = computed(() =>
    this.questions().find(question => question.id === this.questionId())?.type);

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
        this.questions.set(attempt.questions);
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
          this.correctAnswer.set(answerOf(this.currentQuestionType()!, answer.correctOptionIds));
        }
      });
  }

  public onNext(): void {
    const nextQuestionId = this.nextQuestionIdOrUndefined();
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

  private nextQuestionIdOrUndefined(): number | undefined {
    const questions = this.questions();
    const currentIndex = questions.findIndex(question => question.id === this.questionId());
    return currentIndex === -1 ? undefined : questions[currentIndex + 1]?.id;
  }

  private navigateToNextQuestion(nextQuestionId: number): void{
     this.router.navigate(['/quiz-session', this.sessionId, 'attempt', this.attemptId, 'question', nextQuestionId]);
  }

  private navigateToFinalStep(): void {
    this.router.navigate(['/quiz-session', this.sessionId, 'attempt', this.attemptId]);
  }
}
