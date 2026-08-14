import { Component } from '@angular/core';
import { DecisionButtonComponent } from '../decision-button/decision-button.component';
import { DecisionCategory } from '../entities/questionanswer';

@Component({
  selector: 'quizzler-harness-decision-button',
  standalone: true,
  imports: [ DecisionButtonComponent ],
  templateUrl: './harness-decision-button.component.html',
  styleUrl: './harness-decision-button.component.css'
})
export class HarnessDecisionButtonComponent {

  public optionId = 1;
  public isEvaluated = false;
  public lastSelection?: { optionId: number; category: DecisionCategory };

  public choose(selection: { optionId: number; category: DecisionCategory }): void {
    this.lastSelection = selection;
  }
}
