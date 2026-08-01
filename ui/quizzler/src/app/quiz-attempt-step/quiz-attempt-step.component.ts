import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { QuizAttemptService } from '../services/quiz-attemptservice';
import { NgIf } from '@angular/common';

const noEvaluation = -1;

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
  public correctOption = signal(noEvaluation);
  public isEvaluated = computed(() => this.correctOption() !== noEvaluation);

  // The question sequence of the session is loaded once, so advancing to the next
  // question does not require a call to the API.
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
        if (attempt.completed) {
          this.navigateToFinalStep();
        }
      });
  }

  public onAnswerSubmitted(selectedOptionId: number): void {
    this.quizAttemptService.submitAnswer(this.sessionId, this.attemptId, this.questionId(), selectedOptionId)
      .pipe(catchError(err => {
        console.error(err?.message ?? err);
        this.router.navigate(['/error']);
        return of(undefined);
      }))
      .subscribe(answer => {
        if (answer) {
          this.correctOption.set(answer.correctOptionId);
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
    this.correctOption.set(noEvaluation);
  }

  private nextQuestionId(): number | undefined {
    const questionIds = this.questionIds();
    const currentIndex = questionIds.indexOf(this.questionId());
    return currentIndex === -1 ? undefined : questionIds[currentIndex + 1];
  }

  private navigateToFinalStep(): void {
    this.router.navigate(['/quiz-session', this.sessionId, 'attempt', this.attemptId]);
  }
}
