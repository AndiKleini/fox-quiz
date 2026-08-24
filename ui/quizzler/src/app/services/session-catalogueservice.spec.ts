import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { SessionCatalogueService } from './session-catalogueservice';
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
    let page: { content: { label: string; questionCount: number }[] } | undefined;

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

  it('getSessions_when_a_session_has_no_name_then_its_label_is_the_public_id', () => {
    let label: string | undefined;

    service.getSessions('', 0).subscribe(page => (label = page.content[0].label));
    httpMock.expectOne(`${apiBaseUrl}/session?page=0`).flush({
      page: 0, size: 20, totalElements: 1, last: true,
      content: [{ publicId: 'isaqb-pool', questionCount: 45 }]
    });

    expect(label).toBe('isaqb-pool');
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
});
