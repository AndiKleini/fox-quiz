import { Component, DestroyRef, ElementRef, OnDestroy, OnInit, computed, effect, inject, signal, viewChild } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { SessionDashboard } from '../entities/sessiondashboard';
import { DashboardQuestion } from '../entities/dashboardquestion';
import { SessionDashboardService } from '../services/session-dashboardservice';
import { DashboardQuestionComponent } from '../dashboard-question/dashboard-question.component';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

/**
 * Trainer dashboard of a conducted session (REQ_5): the attempt figures of the session and
 * its questions with the figures of the submitted answers.
 *
 * The question list is loaded slice by slice while the trainer scrolls - a sentinel below
 * the last row triggers the next slice as soon as it becomes visible. The order comes from
 * the session's specification, so appending a slice never reorders what is already shown.
 *
 * The view is read-only and discloses the solution of every question; it must not be
 * reachable by a quizzer (REQ_8).
 */
@Component({
  selector: 'quizzler-session-dashboard',
  standalone: true,
  imports: [DashboardQuestionComponent],
  templateUrl: './session-dashboard.component.html',
  styleUrl: './session-dashboard.component.css'
})
export class SessionDashboardComponent implements OnInit, OnDestroy {

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private dashboardService = inject(SessionDashboardService);
  private sessionId = this.route.snapshot.paramMap.get('sessionId') ?? '';

  private sentinel = viewChild<ElementRef<HTMLElement>>('sentinel');
  private observer?: IntersectionObserver;
  private nextPage = 0;
  private destroyRef = inject(DestroyRef);

  public dashboard = signal(SessionDashboard.getEmptyDashboard());
  public questions = signal<DashboardQuestion[]>([]);
  public isLoading = signal(true);
  public isLoadingQuestions = signal(false);
  /** Whether the last slice of the question list has been loaded. */
  public isListComplete = signal(false);

  /** No attempt has been carried out yet - the question structure is shown regardless. */
  public isWithoutAttempts = computed(() => this.dashboard().startedAttempts === 0);

  constructor() {
    effect(() => this.observeSentinel(this.sentinel()?.nativeElement));
  }

  ngOnInit(): void {
    this.dashboardService.getDashboard(this.sessionId)
      .pipe(
        catchError(error => this.toErrorPage(error)),
        takeUntilDestroyed(this.destroyRef))
      .subscribe(dashboard => {
        this.isLoading.set(false);
        if (dashboard) {
          this.dashboard.set(dashboard);
        }
      });
    this.loadNextQuestions();
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  /**
   * Appends the next slice of the question list. Guarded against the sentinel firing again
   * while a slice is still on its way, and against loading past the end of the list.
   */
  public loadNextQuestions(): void {
    if (this.isLoadingQuestions() || this.isListComplete()) {
      return;
    }
    this.isLoadingQuestions.set(true);
    this.dashboardService.getQuestions(this.sessionId, this.nextPage)
      .pipe(
        catchError(error => this.toErrorPage(error)),
        takeUntilDestroyed(this.destroyRef))
      .subscribe(page => {
        this.isLoadingQuestions.set(false);
        if (!page) {
          return;
        }
        this.questions.update(loaded => [...loaded, ...page.content]);
        this.isListComplete.set(page.last);
        this.nextPage++;
      });
  }

  /**
   * Watches the sentinel that sits below the last loaded row. It is absent once the list is
   * complete, and absent in environments without an IntersectionObserver - the list then
   * simply stops growing instead of failing.
   */
  private observeSentinel(element: HTMLElement | undefined): void {
    this.observer?.disconnect();
    if (!element || typeof IntersectionObserver === 'undefined') {
      return;
    }
    this.observer = new IntersectionObserver(
      entries => {
        if (entries.some(entry => entry.isIntersecting)) {
          this.loadNextQuestions();
        }
      });
    this.observer.observe(element);
  }

  private toErrorPage(error: unknown) {
    console.error((error as { message?: string })?.message ?? error);
    this.isLoading.set(false);
    this.isLoadingQuestions.set(false);
    this.router.navigate(['/error']);
    return of(undefined);
  }
}
