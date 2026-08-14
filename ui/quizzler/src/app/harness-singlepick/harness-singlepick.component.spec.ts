import { ComponentFixture, TestBed } from '@angular/core/testing';

import { HarnessSinglepickComponent } from './harness-singlepick.component';

describe('HarnessSinglepickComponent', () => {
  let component: HarnessSinglepickComponent;
  let fixture: ComponentFixture<HarnessSinglepickComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessSinglepickComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(HarnessSinglepickComponent);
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

    expect(text()).toContain('Which statement about layered architectures is right?');
    expect(fixture.nativeElement.querySelectorAll('.option-item').length).toBe(4);
    expect(text()).toContain('selected: none');
  });

  it('evaluating locks the options and reveals the solution', async () => {
    await fixture.whenStable();
    fixture.detectChanges();

    component.toggleEvaluation(true);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.option-checkbox:not([disabled])').length).toBe(0);
    expect(fixture.nativeElement.querySelectorAll('#optcontainer-3.correct').length).toBe(1);
    expect(text()).toContain('evaluated against option 3');
  });

  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }
});
