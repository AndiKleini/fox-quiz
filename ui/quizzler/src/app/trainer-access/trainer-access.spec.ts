import { Component, inject } from '@angular/core';
import { Location } from '@angular/common';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../app.routes';
import { environment } from '../../environments/environment';
import { trainerAccessGuard } from './trainer-access.guard';
import { trainerAccessInterceptor } from './trainer-access.interceptor';

const apiBaseUrl = environment.apiBaseUrl;
const ACCESS_URL = `${apiBaseUrl}/trainer-access`;
const ACCESS_REQUIRED = 'Trainer-Zugang erforderlich';
const NO_ACCESS = { status: 401, statusText: 'Unauthorized' };

/** Reports a failed request the way the real views do. */
@Component({ standalone: true, template: 'trainer view' })
class TrainerViewComponent {
  private router = inject(Router);

  constructor() {
    inject(HttpClient).get(`${apiBaseUrl}/session`)
      .subscribe({ error: () => this.router.navigate(['/error']) });
  }
}

@Component({ standalone: true, template: 'start' })
class StartComponent { }

describe('trainer access', () => {
  let httpMock: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    jest.spyOn(console, 'error').mockImplementation(() => undefined);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'start', component: StartComponent },
          { path: 'trainer/:id', component: TrainerViewComponent, canActivate: [trainerAccessGuard] },
          ...routes.filter(route => ['trainer-access-required', 'error'].includes(route.path!))
        ]),
        provideHttpClient(withInterceptors([trainerAccessInterceptor])),
        provideHttpClientTesting()
      ]
    });
    httpMock = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create('/start');
  });

  afterEach(() => {
    httpMock.verify();
    jest.restoreAllMocks();
  });

  it('every_trainer_view_is_guarded_and_no_other_view', () => {
    const guarded = routes.filter(route => route.canActivate?.includes(trainerAccessGuard)).map(route => route.path);

    expect(guarded).toEqual(['session-catalogue', 'session-start-invite/:sessionId', 'dashboard/:sessionId']);
  });

  it('with_access_the_view_opens', async () => {
    await open('/trainer/1', request => request.flush(null, { status: 204, statusText: 'No Content' }));
    httpMock.expectOne(`${apiBaseUrl}/session`).flush([]);

    expect(text()).toContain('trainer view');
  });

  it('without_access_the_view_requests_nothing_and_its_address_is_kept', async () => {
    await open('/trainer/1?a=b', request => request.flush(null, NO_ACCESS));

    httpMock.expectNone(`${apiBaseUrl}/session`);
    expect(text()).toContain(ACCESS_REQUIRED);
    expect(TestBed.inject(Location).path()).toBe('/trainer/1?a=b');
  });

  it('an_unreachable_api_leads_to_the_error_page', async () => {
    await open('/trainer/1', request => request.error(new ProgressEvent('error')));

    expect(text()).toContain('Something went wrong');
  });

  it('a_failing_api_leads_to_the_error_page', async () => {
    await open('/trainer/1', request => request.flush(null, { status: 500, statusText: 'Error' }));

    expect(text()).toContain('Something went wrong');
  });

  it('an_open_view_that_loses_access_is_replaced_and_its_address_is_kept', async () => {
    await open('/trainer/1', request => request.flush(null, { status: 204, statusText: 'No Content' }));
    httpMock.expectOne(`${apiBaseUrl}/session`).flush(null, NO_ACCESS);
    await harness.fixture.whenStable();

    expect(text()).toContain(ACCESS_REQUIRED);
    expect(TestBed.inject(Location).path()).toBe('/trainer/1');
  });

  it('other_errors_are_still_reported_to_the_view', () => {
    let status: number | undefined;
    TestBed.inject(HttpClient).get(`${apiBaseUrl}/session`).subscribe({ error: error => (status = error.status) });
    httpMock.expectOne(`${apiBaseUrl}/session`).flush(null, { status: 404, statusText: 'Not Found' });

    expect(status).toBe(404);
  });

  it('the_cookie_is_sent_to_the_api_only', () => {
    const http = TestBed.inject(HttpClient);
    http.get(`${apiBaseUrl}/question/1`).subscribe();
    http.get('https://other.example/').subscribe();

    expect(httpMock.expectOne(`${apiBaseUrl}/question/1`).request.withCredentials).toBe(true);
    expect(httpMock.expectOne('https://other.example/').request.withCredentials).toBe(false);
  });

  async function open(url: string, answer: (request: ReturnType<HttpTestingController['expectOne']>) => void) {
    const navigation = TestBed.inject(Router).navigateByUrl(url);
    // the guard asks after the router has matched the route
    await new Promise(resolve => setTimeout(resolve));
    answer(httpMock.expectOne(ACCESS_URL));
    await navigation;
    await harness.fixture.whenStable();
  }

  function text(): string {
    harness.detectChanges();
    return (harness.fixture.nativeElement as HTMLElement).textContent ?? '';
  }
});
