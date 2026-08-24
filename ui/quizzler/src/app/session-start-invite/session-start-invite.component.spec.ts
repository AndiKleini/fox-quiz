import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SessionStartInviteComponent } from './session-start-invite.component';
import { SessionCatalogueService } from '../services/session-catalogueservice';
import { SessionListItem } from '../entities/sessionlistitem';

const SESSION_ID = 'isaqb-pool';

describe('SessionStartInviteComponent', () => {
  let fixture: ComponentFixture<SessionStartInviteComponent>;
  let component: SessionStartInviteComponent;
  let mockRouter: { navigate: jest.Mock; navigateByUrl: jest.Mock };
  let clipboard: { writeText: jest.Mock } | undefined;

  afterEach(() => setClipboard(undefined));

  it('the_link_addresses_the_start_page_of_the_session_absolutely', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    // a phone scanning the code has no context to resolve a relative address against
    expect(component.startUrl()).toBe(`${window.location.origin}/quiz-session/${SESSION_ID}`);
    expect(component.startUrl()).toMatch(/^https?:\/\//);
  });

  it('the_link_is_displayed_as_readable_text', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    expect(element('.invite-url')!.textContent).toContain(`/quiz-session/${SESSION_ID}`);
  });

  it('a_qr_code_is_rendered_as_inline_svg_without_calling_the_api', async () => {
    const service = catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45));
    setupWith(service);
    await fixture.whenStable();
    fixture.detectChanges();

    const code = element('.qr');
    expect(code!.querySelector('svg')).toBeTruthy();
    // the session is read once - the code itself costs no request
    expect(service.getSession).toHaveBeenCalledTimes(1);
  });

  it('the_session_is_named_on_screen', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    expect(component.label()).toBe('iSAQB Pool');
    expect(text()).toContain('iSAQB Pool');
  });

  it('a_session_without_a_name_is_named_by_its_public_id', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, undefined, 45)));

    expect(component.label()).toBe(SESSION_ID);
    expect(text()).toContain(SESSION_ID);
  });

  it('a_session_without_questions_is_published_with_a_warning', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'Leere Session', 0)));

    expect(component.isWithoutQuestions()).toBe(true);
    expect(text()).toContain('keine Fragen');
    // the warning makes it visible, it does not prevent publishing
    expect(element('.qr')).toBeTruthy();
  });

  it('a_session_with_questions_is_published_without_a_warning', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    expect(component.isWithoutQuestions()).toBe(false);
    expect(text()).not.toContain('keine Fragen');
  });

  it('copy_places_the_link_in_the_clipboard_and_confirms_it', async () => {
    setClipboard({ writeText: jest.fn(() => Promise.resolve()) });
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    component.copyLink();
    await Promise.resolve();
    fixture.detectChanges();

    expect(clipboard!.writeText).toHaveBeenCalledWith(component.startUrl());
    expect(component.copyState()).toBe('copied');
    expect(text()).toContain('kopiert');
  });

  it('copy_without_a_clipboard_says_so_and_leaves_the_link_readable', () => {
    setClipboard(undefined);
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    component.copyLink();
    fixture.detectChanges();

    // no clipboard outside a secure context - silently doing nothing is the worse answer
    expect(component.copyState()).toBe('unavailable');
    expect(text()).toContain('nicht möglich');
    expect(element('.invite-url')).toBeTruthy();
  });

  it('copy_when_the_browser_refuses_says_so', async () => {
    setClipboard({ writeText: jest.fn(() => Promise.reject(new Error('denied'))) });
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    component.copyLink();
    await Promise.resolve();
    await Promise.resolve();
    fixture.detectChanges();

    expect(component.copyState()).toBe('unavailable');
  });

  it('an_unknown_session_leads_to_the_error_page', () => {
    setupWith({
      getSession: jest.fn(() => throwError(() => new Error('not found')))
    } as unknown as SessionCatalogueService);

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('nothing_of_the_dashboard_or_of_other_sessions_is_displayed', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    // the page ends up on a beamer in front of the room
    expect(text()).not.toContain('Versuche');
    expect(text()).not.toContain('richtig');
    expect(text()).not.toContain('falsch');
  });

  it('back_leads_to_the_session_catalogue', () => {
    setupWith(catalogueReturning(new SessionListItem(SESSION_ID, 'iSAQB Pool', 45)));

    component.backToCatalogue();

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/session-catalogue']);
  });

  function setupWith(service: SessionCatalogueService): void {
    mockRouter = { navigate: jest.fn(), navigateByUrl: jest.fn() };
    TestBed.configureTestingModule({
      imports: [SessionStartInviteComponent],
      providers: [
        { provide: SessionCatalogueService, useValue: service },
        { provide: Router, useValue: mockRouter },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ sessionId: SESSION_ID }) } }
        }
      ]
    });
    fixture = TestBed.createComponent(SessionStartInviteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  /** jsdom has no clipboard, so the test decides whether the browser offers one. */
  function setClipboard(stub: { writeText: jest.Mock } | undefined): void {
    clipboard = stub;
    Object.defineProperty(navigator, 'clipboard', { value: stub, configurable: true });
  }

  function element<T extends Element>(selector: string): T | null {
    return fixture.nativeElement.querySelector(selector);
  }

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});

function catalogueReturning(session: SessionListItem) {
  return {
    getSession: jest.fn(() => of(session))
  } as unknown as SessionCatalogueService & { getSession: jest.Mock };
}
