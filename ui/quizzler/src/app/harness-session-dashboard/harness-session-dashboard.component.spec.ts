import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { HarnessSessionDashboardComponent } from './harness-session-dashboard.component';

describe('HarnessSessionDashboardComponent', () => {
  let fixture: ComponentFixture<HarnessSessionDashboardComponent>;
  let component: HarnessSessionDashboardComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessSessionDashboardComponent],
      providers: [
        { provide: Router, useValue: { navigate: jest.fn() } },
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({}) } } }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(HarnessSessionDashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders_the_dashboard_with_generated_statistics_and_without_a_backend', () => {
    expect(text()).toContain('Auswertung der Session');
    expect(text()).toContain('gestartete Versuche');
    // the first slice of the generated questions, the rest is loaded while scrolling
    expect(fixture.nativeElement.querySelectorAll('quizzler-dashboard-question')).toHaveLength(20);
  });

  it('switching_to_the_empty_scenario_remounts_the_dashboard_without_attempts', () => {
    component.showScenario('empty');
    fixture.detectChanges();

    expect(text()).toContain('noch kein Versuch');
    expect(text()).toContain('nicht beantwortet');
  });

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});
