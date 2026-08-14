import { ComponentFixture, TestBed } from '@angular/core/testing';

import { HarnessMultipickComponent } from './harness-multipick.component';

describe('HarnessMultipickComponent', () => {
  let component: HarnessMultipickComponent;
  let fixture: ComponentFixture<HarnessMultipickComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessMultipickComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(HarnessMultipickComponent);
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

    expect(text()).toContain('Which qualities does a microservice architecture improve?');
    expect(fixture.nativeElement.querySelectorAll('.option-item').length).toBe(4);
    expect(text()).toContain('Select 2 of 4 options');
    expect(text()).toContain('selected: none');
  });

  it('evaluating locks the options and reveals the solution', async () => {
    await fixture.whenStable();
    fixture.detectChanges();

    component.toggleEvaluation(true);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.option-checkbox:not([disabled])').length).toBe(0);
    expect(fixture.nativeElement.querySelectorAll('#optcontainer-2.correct').length).toBe(1);
    expect(fixture.nativeElement.querySelectorAll('#optcontainer-3.correct').length).toBe(1);
    expect(text()).toContain('evaluated against options [2,3]');
  });

  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }
});
