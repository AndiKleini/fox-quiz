import { ComponentFixture, TestBed } from '@angular/core/testing';

import { HarnessDecisionComponent } from './harness-decision.component';
import { DecisionAnswer } from '../entities/questionanswer';

describe('HarnessDecisionComponent', () => {
  let component: HarnessDecisionComponent;
  let fixture: ComponentFixture<HarnessDecisionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessDecisionComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(HarnessDecisionComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('renders the dummy question without a backend', async () => {
    // the question is resolved asynchronously, so one detectChanges is not enough
    await fixture.whenStable();
    fixture.detectChanges();

    expect(text()).toContain('Refactoring or Not?');
    expect(fixture.nativeElement.querySelectorAll('.option-item').length).toBe(4);
    // the component reports submittability as soon as it is initialised
    expect(text()).toContain('1. isSubmitEnabled: false');
    expect(text()).toContain('selected positives: none');
  });

  it('evaluating locks the mapping and marks every decision', async () => {
    await fixture.whenStable();
    fixture.detectChanges();

    // the harness shares the selection signal with the component, as the attempt step does
    component.selectedAnswer.set(
      new DecisionAnswer([[1, 'POSITIVE'], [2, 'NEGATIVE'], [3, 'POSITIVE'], [4, 'NEGATIVE']]));
    component.toggleEvaluation(true);
    fixture.detectChanges();
    // isCorrect is written by an effect, so it reaches the view one flush later
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.toggle-group button:not([disabled])').length).toBe(0);
    expect(fixture.nativeElement.querySelectorAll('.option-item.correct').length).toBe(4);
    expect(text()).toContain('evaluated against positives [1,3]');
    expect(text()).toContain('selected positives: [1,3]');
    expect(text()).toContain('isCorrect: true');
  });

  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }
});
