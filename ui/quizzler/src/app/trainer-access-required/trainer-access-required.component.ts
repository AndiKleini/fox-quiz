import { Component } from '@angular/core';

/**
 * Shown instead of a trainer view when the caller has no trainer access (REQ_8). It does not
 * reveal whether the requested session exists.
 */
@Component({
  selector: 'quizzler-trainer-access-required',
  standalone: true,
  templateUrl: './trainer-access-required.component.html'
})
export class TrainerAccessRequiredComponent {
}
