import { Component, inject, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { SessionDashboardComponent } from '../session-dashboard/session-dashboard.component';
import { SessionDashboardService } from '../services/session-dashboardservice';
import { SessionDashboard } from '../entities/sessiondashboard';
import { DashboardOption, DashboardQuestion } from '../entities/dashboardquestion';
import { DashboardQuestionPage } from '../entities/dashboardquestionpage';
import { QuestionType } from '../entities/questiontype';

/** Scenarios the harness can put the dashboard into. */
type Scenario = 'filled' | 'empty';

const QUESTION_COUNT = 45;
const PAGE_SIZE = 20;
const ATTEMPT_COUNT = 11;
const TYPES: QuestionType[] = ['SINGLE_PICK', 'MULTI_PICK', 'DECISION'];

/**
 * Serves generated statistics instead of the API - including the paging, so that the
 * endless scrolling of the dashboard can be exercised without a backend.
 */
class StubSessionDashboardService {

  public scenario: Scenario = 'filled';

  getDashboard(): Observable<SessionDashboard> {
    return of(this.scenario === 'empty'
      ? new SessionDashboard('harness-session', 0, 0, QUESTION_COUNT)
      : new SessionDashboard('harness-session', ATTEMPT_COUNT, 7, QUESTION_COUNT));
  }

  getQuestions(_sessionId: string, page: number): Observable<DashboardQuestionPage> {
    const questions = generatedQuestions(this.scenario);
    const from = page * PAGE_SIZE;
    const content = questions.slice(from, from + PAGE_SIZE);
    return of(new DashboardQuestionPage(
      page, PAGE_SIZE, questions.length, from + PAGE_SIZE >= questions.length, content));
  }
}

@Component({
  selector: 'quizzler-harness-session-dashboard',
  standalone: true,
  imports: [SessionDashboardComponent],
  templateUrl: './harness-session-dashboard.component.html',
  styleUrl: './harness-session-dashboard.component.css',
  providers: [{ provide: SessionDashboardService, useClass: StubSessionDashboardService }]
})
export class HarnessSessionDashboardComponent {

  /** The stub the dashboard below is talking to - the harness owns its scenario. */
  private stub = inject(SessionDashboardService) as unknown as StubSessionDashboardService;

  public scenario = signal<Scenario>('filled');

  public questionCount = QUESTION_COUNT;
  public pageSize = PAGE_SIZE;

  /**
   * Switching the scenario re-mounts the dashboard, because it loads its data once on
   * initialisation - exactly as it does when the trainer opens the page.
   */
  public showScenario(scenario: Scenario): void {
    this.stub.scenario = scenario;
    this.scenario.set(scenario);
  }
}

/**
 * A deterministic set of questions covering the three states of a list entry and all three
 * question types: every fifth question is unreached, every third of the remaining ones was
 * answered incorrectly by somebody.
 */
function generatedQuestions(scenario: Scenario): DashboardQuestion[] {
  return Array.from({ length: QUESTION_COUNT }, (_unused, position) => {
    const type = TYPES[position % TYPES.length];
    const isUnanswered = scenario === 'empty' || position % 5 === 0;
    const answerCount = isUnanswered ? 0 : ATTEMPT_COUNT - (position % 4);
    const incorrectCount = isUnanswered ? 0 : (position % 3 === 0 ? Math.ceil(answerCount / 3) : 0);
    return new DashboardQuestion(
      position + 1,
      position,
      `${titleOf(type)} ${position + 1}`,
      `Fragetext der ${titleOf(type)} an Position ${position + 1}.`,
      type,
      answerCount,
      answerCount - incorrectCount,
      incorrectCount,
      generatedOptions(position, answerCount, incorrectCount),
      type === 'DECISION' ? 'ist betroffen' : undefined,
      type === 'DECISION' ? 'ist nicht betroffen' : undefined);
  });
}

function generatedOptions(position: number, answerCount: number, incorrectCount: number): DashboardOption[] {
  const optionCount = 4;
  return Array.from({ length: optionCount }, (_unused, index) => {
    const isCorrect = index === position % optionCount;
    const pickedCount = isCorrect ? answerCount - incorrectCount : Math.round(incorrectCount / 2);
    return new DashboardOption(
      position * 10 + index + 1,
      `${isCorrect ? 'Zutreffende' : 'Verlockende'} Antwortmöglichkeit ${index + 1}`,
      isCorrect,
      pickedCount);
  });
}

function titleOf(type: QuestionType): string {
  switch (type) {
    case 'SINGLE_PICK':
      return 'Einfachauswahl-Frage';
    case 'MULTI_PICK':
      return 'Mehrfachauswahl-Frage';
    case 'DECISION':
      return 'Entscheidungsfrage';
  }
}
