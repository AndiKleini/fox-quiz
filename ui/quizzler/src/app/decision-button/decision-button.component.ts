import { Component, EventEmitter, Input, Output } from '@angular/core';
import { DecisionCategory    } from '../entities/questionanswer';

@Component({
  selector: 'quizzler-decision-button',
  standalone: true,
  imports: [],
  templateUrl: './decision-button.component.html',
  styleUrl: './decision-button.component.css'
})
export class DecisionButtonComponent {

  public selectedDecision: DecisionCategory | null = null;

  @Input() isEvaluated = false;
  @Input() optionId!: number;
  @Input() leftCategoryName!: string;
  @Input() rightCategoryName!: string;
  @Output() selectionChanged = new EventEmitter<{ optionId: number; category: DecisionCategory }>();

  public setCategory(optionId: number, category: DecisionCategory): void {
    this.selectedDecision = category;
    this.selectionChanged.emit({ optionId, category });
  }
}
