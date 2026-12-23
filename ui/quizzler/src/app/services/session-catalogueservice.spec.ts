import { TestBed, fakeAsync, flushMicrotasks } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { SessionCatalogueService } from './session-catalogueservice';
import { SessionImportError } from '../entities/sessionimporterror';
import { SessionListItem } from '../entities/sessionlistitem';
import { environment } from '../../environments/environment';

const apiBaseUrl = environment.apiBaseUrl;

describe('SessionCatalogueService', () => {
  let service: SessionCatalogueService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(SessionCatalogueService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('getSessions_requests_the_asked_for_page_and_maps_the_entries', () => {
    let page: { content: { name: string; questionCount: number }[] } | undefined;

    service.getSessions('', 2).subscribe(loaded => (page = loaded as never));
    httpMock.expectOne(`${apiBaseUrl}/session?page=2`).flush({
      page: 2, size: 20, totalElements: 41, last: true,
      content: [{ publicId: 'isaqb-pool', name: 'iSAQB Pool', questionCount: 45 }]
    });

    expect(page).toMatchObject({ page: 2, size: 20, totalElements: 41, last: true });
    expect(page!.content[0]).toMatchObject({
      publicId: 'isaqb-pool', name: 'iSAQB Pool', questionCount: 45
    });
  });

  it('getSessions_passes_a_search_term_on_to_the_api', () => {
    service.getSessions('workshop teil', 0).subscribe();

    const request = httpMock.expectOne(
      request => request.url === `${apiBaseUrl}/session`
        && request.params.get('search') === 'workshop teil'
        && request.params.get('page') === '0');
    request.flush({ page: 0, size: 20, totalElements: 0, last: true, content: [] });
  });

  it('getSessions_when_the_term_is_empty_then_no_search_parameter_is_sent', () => {
    service.getSessions('   ', 0).subscribe();

    const request = httpMock.expectOne(`${apiBaseUrl}/session?page=0`);
    expect(request.request.params.has('search')).toBe(false);
    request.flush({ page: 0, size: 20, totalElements: 0, last: true, content: [] });
  });

  it('getSessions_when_a_size_is_given_then_it_is_passed_on', () => {
    service.getSessions('', 0, 5).subscribe();

    httpMock.expectOne(`${apiBaseUrl}/session?page=0&size=5`)
      .flush({ page: 0, size: 5, totalElements: 0, last: true, content: [] });
  });

  it('getSessions_when_the_slice_has_no_content_then_it_maps_to_an_empty_list', () => {
    let page: { content: unknown[] } | undefined;

    service.getSessions('', 0).subscribe(loaded => (page = loaded as never));
    httpMock.expectOne(`${apiBaseUrl}/session?page=0`)
      .flush({ page: 0, size: 20, totalElements: 0, last: true });

    expect(page!.content).toEqual([]);
  });

  it('importSessions_sends_the_content_of_the_file_and_maps_the_imported_sessions', fakeAsync(() => {
    let imported: SessionListItem[] | undefined;

    service.importSessions(fileOf('[{ "name": "iSAQB Pool" }]')).subscribe(sessions => (imported = sessions));
    flushMicrotasks();
    const request = httpMock.expectOne({ method: 'POST', url: `${apiBaseUrl}/session` });
    request.flush([{ publicId: 'isaqb-pool', name: 'iSAQB Pool', questionCount: 45 }]);

    expect(request.request.body).toEqual([{ name: 'iSAQB Pool' }]);
    expect(imported).toEqual([new SessionListItem('isaqb-pool', 'iSAQB Pool', 45)]);
  }));

  it.each([
    [400, 'invalid' as const],
    [409, 'name-conflict' as const]
  ])('importSessions_when_the_api_answers_%i_then_every_violation_gets_its_line', fakeAsync(
    (status: number, reason: 'invalid' | 'name-conflict') => {
      const caught = errorOfImport(fileOf('[\n  {\n    "name": "a"\n  }\n]'), status, {
        violations: [{ location: '$[0].name', rule: 'second' }, { location: '$[0]', rule: 'first' }]
      });

      expect(caught).toEqual(new SessionImportError(reason, [
        { line: 2, location: '$[0]', rule: 'first' },
        { line: 3, location: '$[0].name', rule: 'second' }
      ]));
    }));

  it('importSessions_when_the_api_fails_then_the_import_may_be_incomplete', fakeAsync(() => {
    expect(errorOfImport(fileOf('[]'), 500, { status: 500 })).toEqual(new SessionImportError('incomplete', []));
  }));

  it('importSessions_when_the_file_is_no_json_then_nothing_is_sent', fakeAsync(() => {
    let caught: unknown;

    service.importSessions(fileOf('[\n  {')).subscribe({ error: error => (caught = error) });
    flushMicrotasks();

    httpMock.expectNone(`${apiBaseUrl}/session`);
    expect(caught).toEqual(
      new SessionImportError('invalid', [{ line: 2, location: '$', rule: 'must be valid JSON' }]));
  }));

  it('importSessions_when_the_file_cannot_be_read_then_nothing_is_sent', fakeAsync(() => {
    let caught: unknown;
    const unreadable = { text: () => Promise.reject(new Error('gone')) } as unknown as Blob;

    service.importSessions(unreadable).subscribe({ error: error => (caught = error) });
    flushMicrotasks();

    expect(caught).toEqual(new SessionImportError('invalid', []));
  }));

  function errorOfImport(file: Blob, status: number, body: object): unknown {
    let caught: unknown;
    service.importSessions(file).subscribe({ error: error => (caught = error) });
    flushMicrotasks();
    httpMock.expectOne(`${apiBaseUrl}/session`).flush(body, { status, statusText: 'Error' });
    return caught;
  }

  /** jsdom does not implement Blob.text(). */
  function fileOf(text: string): Blob {
    return { text: () => Promise.resolve(text) } as unknown as Blob;
  }
});
