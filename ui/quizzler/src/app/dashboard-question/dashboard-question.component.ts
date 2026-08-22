import { Component, computed, input, signal } from '@angular/core';
import { DashboardOption, DashboardQuestion } from '../entities/dashboardquestion';
import { QuestionType } from '../entities/questiontype';

const TYPE_LABELS: Record<QuestionType, string> = {
  SINGLE_PICK: 'Einfachauswahl',
  MULTI_PICK: 'Mehrfachauswahl',
  DECISION: 'Entscheidung'
};

/**
 * One question of the session dashboard (REQ_5): title, type and the figures of the answers
 * submitted for it, with the per-option figures behind an accordion.
 *
 * The component is a report - it renders figures and owns nothing but its expanded state.
 */
@Component({
  selector: 'quizzler-dashboard-question',
  standalone: true,
  imports: [],
  templateUrl: './dashboard-question.component.html',
  styleUrl: './dashboard-question.component.css'
})
export class DashboardQuestionComponent {

  public question = input.required<DashboardQuestion>();

  public isExpanded = signal(false);

  public typeLabel = computed(() => TYPE_LABELS[this.question().type]);

  /** Position of the question in the session, counted from one for the trainer. */
  public displayPosition = computed(() => this.question().position + 1);

  public toggleOptions(): void {
    this.isExpanded.update(expanded => !expanded);
  }

  public shareOf(option: DashboardOption): number {
    return this.question().shareOf(option);
  }
}
