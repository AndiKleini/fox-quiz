import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { HarnessSessionCatalogueComponent } from './harness-session-catalogue.component';

describe('HarnessSessionCatalogueComponent', () => {
  let fixture: ComponentFixture<HarnessSessionCatalogueComponent>;
  let component: HarnessSessionCatalogueComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessSessionCatalogueComponent],
      providers: [{ provide: Router, useValue: { navigate: jest.fn(), navigateByUrl: jest.fn() } }]
    }).compileComponents();

    fixture = TestBed.createComponent(HarnessSessionCatalogueComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders_the_session_list_with_generated_sessions_and_without_a_backend', () => {
    // the first slice of the generated sessions, the rest is loaded while scrolling
    expect(fixture.nativeElement.querySelectorAll('.session-item')).toHaveLength(20);
    expect(text()).toContain('iSAQB Pool');
  });

  it('lists_a_session_without_a_name_under_its_public_id', () => {
    expect(text()).toContain('11111111-2222-3333-4444-555555555555');
    expect(element('.session-label-unnamed')).toBeTruthy();
  });

  it('the_statistics_link_leads_to_the_dashboard_harness', () => {
    const statistics = element<HTMLAnchorElement>('.session-actions a');

    expect(statistics!.getAttribute('href')).toContain('/harness/dashboard/');
  });

  it('the_invitation_link_leads_to_the_invitation_harness', () => {
    const invite = fixture.nativeElement.querySelectorAll('.session-actions a')[1] as HTMLAnchorElement;

    expect(invite.getAttribute('href')).toContain('/harness/session-start-invite/');
  });

  it('searching_filters_the_generated_sessions_over_all_slices', () => {
    catalogue().search('isaqb');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.session-item')).toHaveLength(2);
    expect(text()).toContain('iSAQB Pool');
    expect(text()).toContain('iSAQB Alle Fragen');
  });

  it('searching_matches_all_words_of_the_term_in_any_order', () => {
    catalogue().search('2 teil');
    fixture.detectChanges();

    expect(text()).toContain('Workshop Teil 1 und 2');
  });

  it('searching_for_something_that_does_not_exist_names_the_term', () => {
    catalogue().search('gibtesnicht');
    fixture.detectChanges();

    expect(text()).toContain('Keine Session gefunden');
    expect(text()).toContain('gibtesnicht');
  });

  it('switching_to_the_empty_scenario_remounts_the_list_without_sessions', () => {
    component.showScenario('empty');
    fixture.detectChanges();

    expect(text()).toContain('Es gibt noch keine Session');
  });

  /** The list component the harness hosts - the harness drives it, it owns no state itself. */
  function catalogue() {
    return fixture.debugElement.query(
      node => node.componentInstance?.constructor?.name === 'SessionCatalogueComponent')
      .componentInstance as { search(term: string): void };
  }

  function element<T extends Element>(selector: string): T | null {
    return fixture.nativeElement.querySelector(selector);
  }

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});
