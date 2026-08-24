import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { HarnessSessionStartInviteComponent } from './harness-session-start-invite.component';

describe('HarnessSessionStartInviteComponent', () => {
  let fixture: ComponentFixture<HarnessSessionStartInviteComponent>;
  let component: HarnessSessionStartInviteComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessSessionStartInviteComponent],
      providers: [
        { provide: Router, useValue: { navigate: jest.fn(), navigateByUrl: jest.fn() } },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ sessionId: 'harness-session' }) } }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(HarnessSessionStartInviteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders_the_invitation_of_a_generated_session_without_a_backend', async () => {
    await fixture.whenStable();
    fixture.detectChanges();

    expect(text()).toContain('iSAQB Pool');
    expect(text()).toContain('/quiz-session/harness-session');
    expect(fixture.nativeElement.querySelector('.qr svg')).toBeTruthy();
  });

  it('switching_to_the_unnamed_scenario_names_the_session_by_its_public_id', () => {
    component.showScenario('unnamed');
    fixture.detectChanges();

    expect(text()).toContain('harness-session');
  });

  it('switching_to_the_scenario_without_questions_shows_the_warning', () => {
    component.showScenario('without-questions');
    fixture.detectChanges();

    expect(text()).toContain('keine Fragen');
  });

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});
