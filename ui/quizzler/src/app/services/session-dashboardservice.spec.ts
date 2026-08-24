import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { SessionDashboardService } from './session-dashboardservice';
import { environment } from '../../environments/environment';

const SESSION_ID = '33d24a21-3f56-42c6-a959-6567ca56139e';
const apiBaseUrl = environment.apiBaseUrl;

describe('SessionDashboardService', () => {
  let service: SessionDashboardService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(SessionDashboardService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('getDashboard_when_session_has_attempts_then_maps_the_figures', () => {
    let loaded: unknown;

    service.getDashboard(SESSION_ID).subscribe(dashboard => (loaded = dashboard));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard`)
      .flush({ sessionId: SESSION_ID, startedAttempts: 12, finishedAttempts: 7, questionCount: 40 });

    expect(loaded).toMatchObject({ startedAttempts: 12, finishedAttempts: 7, questionCount: 40 });
  });

  it('getDashboard_when_attempts_are_open_then_reports_the_difference_as_unfinished', () => {
    let unfinished: number | undefined;

    service.getDashboard(SESSION_ID).subscribe(dashboard => (unfinished = dashboard.unfinishedAttempts));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard`)
      .flush({ sessionId: SESSION_ID, startedAttempts: 12, finishedAttempts: 7, questionCount: 40 });

    expect(unfinished).toBe(5);
  });

  it('getQuestions_requests_the_asked_for_page_and_maps_questions_and_options', () => {
    let page: { content: { title: string; text: string; options: { text: string }[] }[] } | undefined;

    service.getQuestions(SESSION_ID, 2).subscribe(loaded => (page = loaded as never));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=2`).flush({
      page: 2, size: 20, totalElements: 41, last: true,
      content: [{
        questionId: 7, position: 40, title: 'Schichtenarchitektur',
        text: 'In welche Richtung darf eine Schicht zugreifen?', type: 'SINGLE_PICK',
        answerCount: 11, correctCount: 4, incorrectCount: 7,
        positiveCategory: null, negativeCategory: null,
        options: [{ optionId: 1, text: 'Nur nach unten', correct: true, pickedCount: 4 }]
      }]
    });

    expect(page).toMatchObject({ page: 2, size: 20, totalElements: 41, last: true });
    expect(page!.content[0]).toMatchObject({
      questionId: 7, title: 'Schichtenarchitektur',
      text: 'In welche Richtung darf eine Schicht zugreifen?', answerCount: 11, incorrectCount: 7
    });
    expect(page!.content[0].options[0]).toMatchObject({ text: 'Nur nach unten', correct: true, pickedCount: 4 });
  });

  it('getQuestions_when_a_size_is_given_then_it_is_passed_on', () => {
    service.getQuestions(SESSION_ID, 0, 5).subscribe();

    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0&size=5`)
      .flush({ page: 0, size: 5, totalElements: 0, last: true, content: [] });
  });

  it('getQuestions_when_categories_are_null_then_the_question_has_none', () => {
    let question: { positiveCategory?: string; pickedLabel: string } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe(page => (question = page.content[0] as never));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`).flush({
      page: 0, size: 20, totalElements: 1, last: true,
      content: [{
        questionId: 7, position: 0, title: 'Titel', type: 'MULTI_PICK',
        answerCount: 0, correctCount: 0, incorrectCount: 0,
        positiveCategory: null, negativeCategory: null, options: []
      }]
    });

    // null must not survive as a category, otherwise the fallback label never applies
    expect(question!.positiveCategory).toBeUndefined();
    expect(question!.pickedLabel).toBe('gewählt');
  });

  it('getQuestions_when_the_payload_omits_the_lists_then_they_are_empty', () => {
    let page: { content: unknown[] } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe(loaded => (page = loaded as never));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`)
      .flush({ page: 0, size: 20, totalElements: 0, last: true });

    expect(page!.content).toEqual([]);
  });

  it('getDashboard_when_the_session_is_unknown_then_the_404_reaches_the_caller', () => {
    let failure: { status: number } | undefined;
    let loaded: unknown;

    service.getDashboard(SESSION_ID).subscribe({
      next: dashboard => (loaded = dashboard),
      error: error => (failure = error)
    });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard`)
      .flush('Session not found', { status: 404, statusText: 'Not Found' });

    // an unknown session must not turn into an empty dashboard - zero figures mean
    // "no attempt yet", which is a different statement than "no such session"
    expect(failure!.status).toBe(404);
    expect(loaded).toBeUndefined();
  });

  it('getDashboard_when_the_api_fails_then_the_500_reaches_the_caller', () => {
    let failure: { status: number } | undefined;

    service.getDashboard(SESSION_ID).subscribe({ next: () => undefined, error: error => (failure = error) });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard`)
      .flush('boom', { status: 500, statusText: 'Internal Server Error' });

    expect(failure!.status).toBe(500);
  });

  it('getDashboard_when_the_api_is_unreachable_then_the_network_error_reaches_the_caller', () => {
    let failure: { status: number } | undefined;

    service.getDashboard(SESSION_ID).subscribe({ next: () => undefined, error: error => (failure = error) });
    // no response at all: API down, dev server not running or the request rejected by CORS
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard`).error(new ProgressEvent('error'));

    expect(failure!.status).toBe(0);
  });

  it('getQuestions_when_the_session_is_unknown_then_the_404_reaches_the_caller', () => {
    let failure: { status: number } | undefined;
    let loaded: unknown;

    service.getQuestions(SESSION_ID, 0).subscribe({
      next: page => (loaded = page),
      error: error => (failure = error)
    });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`)
      .flush('Session not found', { status: 404, statusText: 'Not Found' });

    // likewise: a failed slice must not look like the end of the list
    expect(failure!.status).toBe(404);
    expect(loaded).toBeUndefined();
  });

  it('getQuestions_when_the_page_is_rejected_then_the_400_reaches_the_caller', () => {
    let failure: { status: number } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe({ next: () => undefined, error: error => (failure = error) });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`)
      .flush('Page must not be negative', { status: 400, statusText: 'Bad Request' });

    expect(failure!.status).toBe(400);
  });

  it('getQuestions_when_the_api_is_unreachable_then_the_network_error_reaches_the_caller', () => {
    let failure: { status: number } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe({ next: () => undefined, error: error => (failure = error) });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`)
      .error(new ProgressEvent('error'));

    expect(failure!.status).toBe(0);
  });

  it('getQuestions_when_a_later_slice_fails_then_only_that_slice_fails', () => {
    let firstPage: { content: unknown[] } | undefined;
    let secondFailure: { status: number } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe(page => (firstPage = page as never));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`)
      .flush({ page: 0, size: 20, totalElements: 40, last: false, content: [] });

    service.getQuestions(SESSION_ID, 1).subscribe({ next: () => undefined, error: error => (secondFailure = error) });
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=1`)
      .flush('boom', { status: 500, statusText: 'Internal Server Error' });

    expect(firstPage).toBeDefined();
    expect(secondFailure!.status).toBe(500);
  });

  it('getQuestions_for_a_decision_question_keeps_the_category_names', () => {
    let question: { pickedLabel: string; notPickedLabel: string } | undefined;

    service.getQuestions(SESSION_ID, 0).subscribe(page => (question = page.content[0] as never));
    httpMock.expectOne(`${apiBaseUrl}/session/${SESSION_ID}/dashboard/questions?page=0`).flush({
      page: 0, size: 20, totalElements: 1, last: true,
      content: [{
        questionId: 7, position: 0, title: 'Titel', type: 'DECISION',
        answerCount: 3, correctCount: 1, incorrectCount: 2,
        positiveCategory: 'ist betroffen', negativeCategory: 'ist nicht betroffen',
        options: [{ optionId: 1, text: 'Option', correct: true, pickedCount: 2 }]
      }]
    });

    expect(question!.pickedLabel).toBe('ist betroffen');
    expect(question!.notPickedLabel).toBe('ist nicht betroffen');
  });
});
