import { ComponentFixture, TestBed } from '@angular/core/testing';

import { HarnessDecisionButtonComponent } from './harness-decision-button.component';

describe('HarnessDecisionButtonComponent', () => {
  let component: HarnessDecisionButtonComponent;
  let fixture: ComponentFixture<HarnessDecisionButtonComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HarnessDecisionButtonComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(HarnessDecisionButtonComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
