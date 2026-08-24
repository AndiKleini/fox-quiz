import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SessionDashboardComponent } from './session-dashboard.component';
import { SessionDashboardService } from '../services/session-dashboardservice';
import { SessionDashboard } from '../entities/sessiondashboard';
import { DashboardOption, DashboardQuestion } from '../entities/dashboardquestion';
import { DashboardQuestionPage } from '../entities/dashboardquestionpage';

const SESSION_ID = '33d24a21-3f56-42c6-a959-6567ca56139e';

describe('SessionDashboardComponent', () => {
  let fixture: ComponentFixture<SessionDashboardComponent>;
  let component: SessionDashboardComponent;
  let mockRouter: { navigate: jest.Mock };

  it('load_renders_the_attempt_figures_of_the_session', () => {
    setupWith(dashboardServiceReturning(new SessionDashboard(SESSION_ID, 12, 7, 40), firstPage()));

    expect(component.dashboard().startedAttempts).toBe(12);
    expect(text()).toContain('12');
    expect(text()).toContain('gestartete Versuche');
    expect(text()).toContain('abgeschlossene Versuche');
  });

  it('load_renders_the_first_slice_of_the_question_list', () => {
    setupWith(dashboardServiceReturning(new SessionDashboard(SESSION_ID, 12, 7, 40), firstPage()));

    expect(component.questions().map(loaded => loaded.questionId)).toEqual([1, 2]);
    expect(text()).toContain('Erste Frage');
    expect(component.isListComplete()).toBe(false);
  });

  it('scroll_appends_the_next_slice_in_a_stable_order_and_stops_at_the_last_one', () => {
    const service = dashboardServiceReturning(
      new SessionDashboard(SESSION_ID, 12, 7, 40), firstPage(), lastPage());
    setupWith(service);

    component.loadNextQuestions();
    fixture.detectChanges();

    expect(service.getQuestions).toHaveBeenNthCalledWith(1, SESSION_ID, 0);
    expect(service.getQuestions).toHaveBeenNthCalledWith(2, SESSION_ID, 1);
    expect(component.questions().map(loaded => loaded.questionId)).toEqual([1, 2, 3]);
    expect(component.isListComplete()).toBe(true);
  });

  it('scroll_when_the_list_is_complete_then_no_further_slice_is_requested', () => {
    const service = dashboardServiceReturning(new SessionDashboard(SESSION_ID, 12, 7, 40), lastPage());
    setupWith(service);

    component.loadNextQuestions();

    // the sentinel keeps firing while it is visible - the guard has to absorb that
    expect(service.getQuestions).toHaveBeenCalledTimes(1);
  });

  it('load_when_no_attempt_was_carried_out_then_the_questions_are_listed_with_zero_figures', () => {
    const unanswered = new DashboardQuestion(1, 0, 'Erste Frage', 'Text der ersten Frage', 'SINGLE_PICK', 0, 0, 0,
      [new DashboardOption(1, 'Antwort', true, 0)]);
    setupWith(dashboardServiceReturning(
      new SessionDashboard(SESSION_ID, 0, 0, 1),
      new DashboardQuestionPage(0, 20, 1, true, [unanswered])));

    expect(component.isWithoutAttempts()).toBe(true);
    expect(text()).toContain('noch kein Versuch');
    expect(text()).toContain('Erste Frage');
    expect(text()).toContain('nicht beantwortet');
  });

  it('load_when_the_dashboard_call_fails_then_it_routes_to_the_error_page', () => {
    const service = {
      getDashboard: jest.fn(() => throwError(() => ({ message: 'boom', status: 500 }))),
      getQuestions: jest.fn(() => of(firstPage()))
    } as unknown as SessionDashboardService;

    setupWith(service);

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('load_when_the_question_call_fails_then_it_routes_to_the_error_page', () => {
    const service = {
      getDashboard: jest.fn(() => of(new SessionDashboard(SESSION_ID, 1, 0, 1))),
      getQuestions: jest.fn(() => throwError(() => ({ message: 'boom', status: 500 })))
    } as unknown as SessionDashboardService;

    setupWith(service);

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
    expect(component.isLoadingQuestions()).toBe(false);
  });

  it('scroll_when_a_later_slice_fails_then_the_loaded_questions_stay_and_it_routes_to_the_error_page', () => {
    const getQuestions = jest.fn()
      .mockReturnValueOnce(of(firstPage()))
      .mockReturnValueOnce(throwError(() => ({ message: 'boom', status: 500 })));
    const service = {
      getDashboard: jest.fn(() => of(new SessionDashboard(SESSION_ID, 12, 7, 40))),
      getQuestions
    } as unknown as SessionDashboardService;
    setupWith(service);

    component.loadNextQuestions();
    fixture.detectChanges();

    // what was already scrolled past must not disappear because a later slice failed
    expect(component.questions().map(loaded => loaded.questionId)).toEqual([1, 2]);
    expect(text()).toContain('Erste Frage');
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
    // the guard has to be released, otherwise a retry could never load anything again
    expect(component.isLoadingQuestions()).toBe(false);
  });

  function setupWith(service: SessionDashboardService): void {
    mockRouter = { navigate: jest.fn() };
    TestBed.configureTestingModule({
      imports: [SessionDashboardComponent],
      providers: [
        { provide: SessionDashboardService, useValue: service },
        { provide: Router, useValue: mockRouter },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ sessionId: SESSION_ID }) } }
        }
      ]
    });
    fixture = TestBed.createComponent(SessionDashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});

function dashboardServiceReturning(dashboard: SessionDashboard, ...pages: DashboardQuestionPage[]) {
  const getQuestions = jest.fn();
  pages.forEach(page => getQuestions.mockReturnValueOnce(of(page)));
  return {
    getDashboard: jest.fn(() => of(dashboard)),
    getQuestions
  } as unknown as SessionDashboardService & { getQuestions: jest.Mock };
}

function firstPage(): DashboardQuestionPage {
  return new DashboardQuestionPage(0, 2, 3, false, [
    new DashboardQuestion(1, 0, 'Erste Frage', 'Text der ersten Frage', 'SINGLE_PICK', 11, 4, 7,
      [new DashboardOption(1, 'Antwort', true, 4)]),
    new DashboardQuestion(2, 1, 'Zweite Frage', 'Text der zweiten Frage', 'MULTI_PICK', 11, 11, 0, [])
  ]);
}

function lastPage(): DashboardQuestionPage {
  return new DashboardQuestionPage(1, 2, 3, true, [
    new DashboardQuestion(3, 2, 'Dritte Frage', 'Text der dritten Frage', 'DECISION', 0, 0, 0, [],
      'ist betroffen', 'ist nicht betroffen')
  ]);
}
