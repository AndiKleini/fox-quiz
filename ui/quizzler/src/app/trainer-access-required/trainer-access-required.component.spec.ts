import { TestBed } from '@angular/core/testing';
import { TrainerAccessRequiredComponent } from './trainer-access-required.component';

describe('TrainerAccessRequiredComponent', () => {
  it('says_that_trainer_access_is_required', () => {
    const fixture = TestBed.createComponent(TrainerAccessRequiredComponent);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Trainer-Zugang erforderlich');
  });
});
