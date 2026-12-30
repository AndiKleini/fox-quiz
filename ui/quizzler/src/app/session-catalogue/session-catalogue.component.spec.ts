import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { SessionCatalogueComponent } from './session-catalogue.component';
import { SessionCatalogueService } from '../services/session-catalogueservice';
import { SessionImportError } from '../entities/sessionimporterror';
import { SessionListItem } from '../entities/sessionlistitem';
import { SessionPage } from '../entities/sessionpage';

/** How long the search waits for the trainer to stop typing. */
const DEBOUNCE_MS = 300;

describe('SessionCatalogueComponent', () => {
  let fixture: ComponentFixture<SessionCatalogueComponent>;
  let component: SessionCatalogueComponent;
  let mockRouter: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  it('load_renders_the_first_slice_with_label_public_id_and_question_count', () => {
    setupWith(catalogueReturning(firstPage()));

    expect(component.sessions().map(session => session.publicId)).toEqual(['isaqb-all', 'isaqb-pool']);
    expect(text()).toContain('iSAQB Alle Fragen');
    expect(text()).toContain('isaqb-all');
    expect(text()).toContain('38 Fragen');
  });

  it('load_when_a_session_has_one_question_then_the_count_is_singular', () => {
    setupWith(catalogueReturning(new SessionPage(0, 20, 1, true, [new SessionListItem('single', 'Single', 1)])));

    expect(fixture.nativeElement.querySelector('.session-questions').textContent).toBe('1 Frage');
  });

  it('scroll_appends_the_next_slice_and_stops_at_the_last_one', () => {
    const service = catalogueReturning(firstPage(), lastPage());
    setupWith(service);

    component.loadNextSessions();
    fixture.detectChanges();

    expect(service.getSessions).toHaveBeenNthCalledWith(1, '', 0);
    expect(service.getSessions).toHaveBeenNthCalledWith(2, '', 1);
    expect(component.sessions().map(session => session.publicId))
      .toEqual(['isaqb-all', 'isaqb-pool', 'workshop']);
    expect(component.isListComplete()).toBe(true);
  });

  it('scroll_when_the_list_is_complete_then_no_further_slice_is_requested', () => {
    const service = catalogueReturning(lastPage());
    setupWith(service);

    component.loadNextSessions();

    expect(service.getSessions).toHaveBeenCalledTimes(1);
  });

  it('scroll_while_a_slice_is_on_its_way_then_the_sentinel_is_absorbed', () => {
    const service = catalogueReturning(firstPage());
    setupWith(service);
    (service.getSessions as jest.Mock).mockReturnValue(new Subject());

    component.loadNextSessions();
    component.loadNextSessions();

    // the sentinel keeps firing while it is visible - the guard has to absorb that
    expect(service.getSessions).toHaveBeenCalledTimes(2);
  });

  it('search_restarts_the_list_at_the_first_slice_with_the_term', fakeAsync(() => {
    const service = catalogueReturning(firstPage(), matchPage());
    setupWith(service);

    type('workshop');
    tick(DEBOUNCE_MS);
    fixture.detectChanges();

    expect(service.getSessions).toHaveBeenNthCalledWith(2, 'workshop', 0);
    // the entries of the previous term are dropped, not filtered
    expect(component.sessions().map(session => session.publicId)).toEqual(['workshop']);
  }));

  it('search_when_nothing_matches_then_the_term_is_named_in_the_empty_result', fakeAsync(() => {
    setupWith(catalogueReturning(firstPage(), emptyPage()));

    type('gibtesnicht');
    tick(DEBOUNCE_MS);
    fixture.detectChanges();

    expect(component.isWithoutMatch()).toBe(true);
    expect(component.isWithoutSessions()).toBe(false);
    expect(text()).toContain('Keine Session gefunden');
    expect(text()).toContain('gibtesnicht');
  }));

  it('load_when_no_session_exists_at_all_then_that_is_distinguishable_from_no_match', () => {
    setupWith(catalogueReturning(emptyPage()));

    expect(component.isWithoutSessions()).toBe(true);
    expect(component.isWithoutMatch()).toBe(false);
    expect(text()).toContain('Es gibt noch keine Session');
  });

  it('search_discards_a_slice_that_arrives_for_a_term_the_trainer_has_changed', fakeAsync(() => {
    const slow = new Subject<SessionPage>();
    const service = catalogueReturning(firstPage());
    setupWith(service);

    (service.getSessions as jest.Mock).mockReturnValueOnce(slow);
    type('work');
    tick(DEBOUNCE_MS);
    (service.getSessions as jest.Mock).mockReturnValueOnce(of(matchPage()));
    type('workshop');
    tick(DEBOUNCE_MS);

    // the answer for 'work' arrives late - nobody is looking at that term any more
    slow.next(new SessionPage(0, 20, 1, true, [new SessionListItem('veraltet', 'Veraltet', 1)]));
    fixture.detectChanges();

    expect(component.sessions().map(session => session.publicId)).toEqual(['workshop']);
    expect(text()).not.toContain('Veraltet');
  }));

  it('search_while_the_trainer_is_typing_then_only_the_final_term_is_requested', fakeAsync(() => {
    const service = catalogueReturning(firstPage(), matchPage());
    setupWith(service);

    type('w');
    tick(DEBOUNCE_MS - 1);
    type('work');
    tick(DEBOUNCE_MS - 1);
    type('workshop');
    tick(DEBOUNCE_MS - 1);

    // every keystroke restarted the wait - nothing beyond the first slice has been sent yet
    expect(service.getSessions).toHaveBeenCalledTimes(1);

    tick(1);
    expect(service.getSessions).toHaveBeenCalledTimes(2);
    expect(service.getSessions).toHaveBeenLastCalledWith('workshop', 0);
  }));

  it('load_requests_the_first_slice_only_once', fakeAsync(() => {
    const service = catalogueReturning(firstPage());
    setupWith(service);

    tick(DEBOUNCE_MS);

    // the initial empty term must not pass the debounce as a second search
    expect(service.getSessions).toHaveBeenCalledTimes(1);
  }));

  it('search_when_the_term_is_typed_back_to_the_shown_one_then_no_request_is_sent', fakeAsync(() => {
    const service = catalogueReturning(firstPage());
    setupWith(service);

    type('x');
    type('');
    tick(DEBOUNCE_MS);

    expect(service.getSessions).toHaveBeenCalledTimes(1);
  }));

  it('scroll_when_the_sentinel_is_still_visible_after_a_slice_then_loading_continues', () => {
    const observers = FakeIntersectionObserver.install();
    try {
      const service = catalogueReturning(firstPage(), middlePage(), lastPage());
      setupWith(service);
      const armedAfterFirstSlice = observers.observeCount;

      // the slice did not push the sentinel out of view, so no further intersection event
      // follows - the component has to observe it anew or the list stalls here
      component.loadNextSessions();
      fixture.detectChanges();

      expect(observers.observeCount).toBeGreaterThan(armedAfterFirstSlice);
      observers.triggerVisible();
      expect(service.getSessions).toHaveBeenCalledTimes(3);
      expect(component.isListComplete()).toBe(true);
    } finally {
      observers.restore();
    }
  });

  it('scroll_when_the_last_slice_arrived_then_the_sentinel_is_not_armed_again', () => {
    const observers = FakeIntersectionObserver.install();
    try {
      setupWith(catalogueReturning(firstPage(), lastPage()));
      const armedAfterFirstSlice = observers.observeCount;

      component.loadNextSessions();
      fixture.detectChanges();

      expect(component.isListComplete()).toBe(true);
      expect(observers.observeCount).toBe(armedAfterFirstSlice);
    } finally {
      observers.restore();
    }
  });

  it('select_navigates_to_the_statistics_of_the_session_by_public_id', () => {
    setupWith(catalogueReturning(firstPage()));

    component.openStatistics(component.sessions()[0]);

    expect(mockRouter.navigateByUrl).toHaveBeenCalledWith('/dashboard/isaqb-all');
  });

  it('select_when_a_statistics_route_is_given_then_it_is_used', () => {
    setupWith(catalogueReturning(firstPage()));
    fixture.componentRef.setInput('statisticsRoute', '/harness/dashboard');
    fixture.detectChanges();

    expect(component.statisticsLinkOf(component.sessions()[0])).toBe('/harness/dashboard/isaqb-all');
  });

  it('select_navigates_to_the_invitation_of_the_session_by_public_id', () => {
    setupWith(catalogueReturning(firstPage()));

    component.openInvite(component.sessions()[0]);

    expect(mockRouter.navigateByUrl).toHaveBeenCalledWith('/session-start-invite/isaqb-all');
  });

  it('every_entry_offers_the_statistics_and_the_invitation_side_by_side', () => {
    setupWith(catalogueReturning(firstPage()));

    const actions = fixture.nativeElement.querySelectorAll('.session-item .session-actions a');
    expect(actions).toHaveLength(4);
    expect((actions[0] as HTMLAnchorElement).getAttribute('href')).toBe('/dashboard/isaqb-all');
    expect((actions[1] as HTMLAnchorElement).getAttribute('href')).toBe('/session-start-invite/isaqb-all');
    expect(text()).toContain('Veröffentlichen');
  });

  it('load_when_the_list_fails_then_the_error_page_is_shown_and_the_guard_is_released', () => {
    setupWith({
      getSessions: jest.fn(() => throwError(() => new Error('boom')))
    } as unknown as SessionCatalogueService);

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
    // the guard has to be released, otherwise a retry could never load anything again
    expect(component.isLoadingMore()).toBe(false);
  });

  it('import_button_opens_the_file_dialogue', () => {
    setupWith(catalogueReturning(firstPage()));
    const fileDialogue = jest.spyOn(element<HTMLInputElement>('.import-input')!, 'click').mockImplementation();

    element<HTMLButtonElement>('.import-button')!.click();

    expect(fileDialogue).toHaveBeenCalled();
  });

  it('import_sends_the_chosen_file_and_restarts_the_list_with_the_current_term', fakeAsync(() => {
    const service = catalogueReturning(firstPage(), matchPage(), matchPage());
    service.importSessions.mockReturnValue(of([new SessionListItem('workshop', 'Workshop', 5)]));
    setupWith(service);
    type('workshop');
    tick(DEBOUNCE_MS);

    const file = chooseFile();

    expect(service.importSessions).toHaveBeenCalledWith(file);
    expect(service.getSessions).toHaveBeenCalledTimes(3);
    expect(service.getSessions).toHaveBeenLastCalledWith('workshop', 0);
    expect(component.sessions()).toHaveLength(1);
    expect(text()).toContain('Importiert: Workshop');
  }));

  it('import_while_it_is_running_then_no_second_one_can_be_started', () => {
    const service = catalogueReturning(firstPage());
    service.importSessions.mockReturnValue(new Subject());
    setupWith(service);

    chooseFile();

    expect(element<HTMLButtonElement>('.import-button')!.disabled).toBe(true);
    expect(text()).toContain('Datei wird importiert');
  });

  it('import_when_the_file_is_invalid_then_every_violation_is_shown_and_the_list_stays', () => {
    const service = catalogueReturning(firstPage());
    service.importSessions.mockReturnValue(throwError(() =>
      new SessionImportError('invalid', [
        { line: 3, location: '$[0].name', rule: 'rule one' },
        { line: 12, location: '$[1]', rule: 'rule two' }
      ])));
    setupWith(service);

    chooseFile();

    expect(text()).toContain('Die Datei ist ungültig');
    expect(text()).toContain('Zeile 3: $[0].name rule one');
    expect(text()).toContain('Zeile 12: $[1] rule two');
    expect(service.getSessions).toHaveBeenCalledTimes(1);
    expect(mockRouter.navigate).not.toHaveBeenCalled();
    expect(element<HTMLButtonElement>('.import-button')!.disabled).toBe(false);
  });

  it('import_when_a_name_is_taken_then_that_is_said', () => {
    const service = catalogueReturning(firstPage());
    service.importSessions.mockReturnValue(throwError(() => new SessionImportError('name-conflict', [])));
    setupWith(service);

    chooseFile();

    expect(text()).toContain('bereits vergeben');
  });

  it('import_when_it_is_incomplete_then_repeating_it_is_suggested_and_the_list_is_restarted', () => {
    const service = catalogueReturning(firstPage(), firstPage());
    service.importSessions.mockReturnValue(throwError(() => new SessionImportError('incomplete', [])));
    setupWith(service);

    chooseFile();

    expect(text()).toContain('erneut hochgeladen');
    expect(service.getSessions).toHaveBeenCalledTimes(2);
  });

  it('import_discards_a_slice_requested_before_the_list_was_restarted', () => {
    const slow = new Subject<SessionPage>();
    const service = catalogueReturning(firstPage());
    service.getSessions.mockReturnValueOnce(slow).mockReturnValueOnce(of(firstPage()));
    service.importSessions.mockReturnValue(of([]));
    setupWith(service);
    component.loadNextSessions();

    chooseFile();
    // same term as the current list, so the term alone does not reveal that it is outdated
    slow.next(lastPage());

    expect(component.sessions().map(session => session.publicId)).toEqual(['isaqb-all', 'isaqb-pool']);
  });

  function chooseFile(): File {
    const file = new File(['[]'], 'sessions.json', { type: 'application/json' });
    component.onFileChosen({ files: [file], value: 'sessions.json' } as unknown as HTMLInputElement);
    fixture.detectChanges();
    return file;
  }

  function setupWith(service: SessionCatalogueService): void {
    mockRouter = { navigate: jest.fn(), navigateByUrl: jest.fn() };
    TestBed.configureTestingModule({
      imports: [SessionCatalogueComponent],
      providers: [
        { provide: SessionCatalogueService, useValue: service },
        { provide: Router, useValue: mockRouter }
      ]
    });
    fixture = TestBed.createComponent(SessionCatalogueComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  function element<T extends Element>(selector: string): T | null {
    return fixture.nativeElement.querySelector(selector);
  }

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }

  /** Types into the search field as the trainer would - the term still has to pass the debounce. */
  function type(term: string): void {
    const input = element<HTMLInputElement>('.search-input')!;
    input.value = term;
    input.dispatchEvent(new Event('input'));
    // toObservable emits from an effect, which runs during change detection
    fixture.detectChanges();
  }
});

/**
 * A stand-in for the browser's IntersectionObserver, which jsdom does not provide. It records
 * how often the component armed the sentinel and can report it as visible on demand.
 */
class FakeIntersectionObserver {

  private static observers: FakeIntersectionObserver[] = [];
  private static previous: unknown;

  private callback: (entries: { isIntersecting: boolean }[]) => void;

  constructor(callback: (entries: { isIntersecting: boolean }[]) => void) {
    this.callback = callback;
    FakeIntersectionObserver.observers.push(this);
  }

  static install() {
    FakeIntersectionObserver.observers = [];
    FakeIntersectionObserver.previous = (globalThis as Record<string, unknown>)['IntersectionObserver'];
    (globalThis as Record<string, unknown>)['IntersectionObserver'] = FakeIntersectionObserver;
    return {
      get observeCount(): number {
        return FakeIntersectionObserver.observers.reduce((sum, observer) => sum + observer.observed, 0);
      },
      triggerVisible(): void {
        FakeIntersectionObserver.observers.forEach(observer => observer.callback([{ isIntersecting: true }]));
      },
      restore(): void {
        (globalThis as Record<string, unknown>)['IntersectionObserver'] = FakeIntersectionObserver.previous;
      }
    };
  }

  public observed = 0;

  observe(): void {
    this.observed++;
  }

  disconnect(): void {
    // nothing to release in the stand-in
  }
}

function middlePage(): SessionPage {
  return new SessionPage(1, 2, 5, false, [
    new SessionListItem('mitte', 'Mitte', 2)
  ]);
}

function catalogueReturning(...pages: SessionPage[]) {
  const getSessions = jest.fn();
  pages.forEach(page => getSessions.mockReturnValueOnce(of(page)));
  return { getSessions, importSessions: jest.fn() } as unknown as
    SessionCatalogueService & { getSessions: jest.Mock; importSessions: jest.Mock };
}

function firstPage(): SessionPage {
  return new SessionPage(0, 2, 3, false, [
    new SessionListItem('isaqb-all', 'iSAQB Alle Fragen', 38),
    new SessionListItem('isaqb-pool', 'iSAQB Pool', 45)
  ]);
}

function lastPage(): SessionPage {
  return new SessionPage(1, 2, 3, true, [
    new SessionListItem('workshop', 'Workshop Teil 1 und 2', 5)
  ]);
}

function matchPage(): SessionPage {
  return new SessionPage(0, 20, 1, true, [
    new SessionListItem('workshop', 'Workshop Teil 1 und 2', 5)
  ]);
}

function emptyPage(): SessionPage {
  return new SessionPage(0, 20, 0, true, []);
}
