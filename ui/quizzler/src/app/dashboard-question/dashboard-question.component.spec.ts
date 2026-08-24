import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DashboardQuestionComponent } from './dashboard-question.component';
import { DashboardOption, DashboardQuestion } from '../entities/dashboardquestion';

describe('DashboardQuestionComponent', () => {
  let fixture: ComponentFixture<DashboardQuestionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [DashboardQuestionComponent] }).compileComponents();
    fixture = TestBed.createComponent(DashboardQuestionComponent);
  });

  it('render_when_question_was_answered_incorrectly_then_it_is_marked', () => {
    show(question({ answerCount: 11, correctCount: 4, incorrectCount: 7 }));

    expect(text()).toContain('4 richtig');
    expect(text()).toContain('7 falsch');
    expect(element('.question-marked')).toBeTruthy();
    expect(element('.question-unanswered')).toBeFalsy();
  });

  it('render_when_everybody_answered_correctly_then_it_is_not_marked', () => {
    show(question({ answerCount: 11, correctCount: 11, incorrectCount: 0 }));

    expect(element('.question-marked')).toBeFalsy();
    expect(element('.question-unanswered')).toBeFalsy();
  });

  it('render_when_nobody_reached_the_question_then_it_is_shown_as_unanswered', () => {
    show(question({ answerCount: 0, correctCount: 0, incorrectCount: 0 }));

    expect(text()).toContain('nicht beantwortet');
    expect(text()).not.toContain('0 richtig');
    expect(element('.question-unanswered')).toBeTruthy();
    expect(element('.question-marked')).toBeFalsy();
  });

  it('render_shows_the_position_counted_from_one_and_the_type_in_german', () => {
    show(question({ position: 6, type: 'MULTI_PICK' }));

    expect(element('.question-position')!.textContent).toContain('7');
    expect(text()).toContain('Mehrfachauswahl');
  });

  it('render_shows_the_id_of_the_question_on_the_accordion_button', () => {
    show(question({ questionId: 815 }));

    // the trainer names the question towards the attendees without opening it
    expect(element('.question-header')!.textContent).toContain('815');
  });

  it('the_question_text_is_hidden_until_the_accordion_is_opened', () => {
    show(question({ text: 'In welche Richtung darf eine Schicht zugreifen?' }));

    expect(element('.question-text')).toBeFalsy();

    open();

    expect(element('.question-text')!.textContent)
      .toContain('In welche Richtung darf eine Schicht zugreifen?');
  });

  it('the_id_stays_visible_while_the_accordion_is_open', () => {
    show(question({ questionId: 815 }));
    open();

    expect(element('.question-header')!.textContent).toContain('815');
  });

  it('options_are_hidden_until_the_accordion_is_opened', () => {
    show(question({}));

    expect(element('.option-list')).toBeFalsy();

    element<HTMLButtonElement>('.question-header')!.click();
    fixture.detectChanges();

    expect(element('.option-list')).toBeTruthy();
    expect(text()).toContain('Nur nach unten');
  });

  it('options_show_the_pick_count_with_its_share_of_the_counted_answers', () => {
    show(question({
      answerCount: 11, correctCount: 4, incorrectCount: 7,
      options: [new DashboardOption(1, 'Nur nach unten', true, 4),
                new DashboardOption(2, 'In jede Richtung', false, 7)]
    }));
    open();

    // the denominator is the number of answers to this question, not the attempts
    expect(text()).toContain('gewählt: 4 (36 %)');
    expect(text()).toContain('gewählt: 7 (64 %)');
  });

  it('options_when_nobody_answered_then_every_share_is_zero_percent', () => {
    show(question({ answerCount: 0, correctCount: 0, incorrectCount: 0,
      options: [new DashboardOption(1, 'Nur nach unten', true, 0)] }));
    open();

    expect(text()).toContain('gewählt: 0 (0 %)');
    expect(text()).not.toContain('NaN');
  });

  it('options_state_the_correctness_of_the_option_itself', () => {
    show(question({ options: [new DashboardOption(1, 'Nur nach unten', true, 4),
                              new DashboardOption(2, 'In jede Richtung', false, 7)] }));
    open();

    const states = Array.from(fixture.nativeElement.querySelectorAll('.option-state'))
      .map(state => (state as HTMLElement).textContent!.trim());
    expect(states).toEqual(['richtig', 'falsch']);
  });

  it('options_of_a_decision_question_are_labelled_with_its_first_category', () => {
    show(question({
      type: 'DECISION', answerCount: 4, correctCount: 1, incorrectCount: 3,
      positiveCategory: 'ist betroffen', negativeCategory: 'ist nicht betroffen',
      options: [new DashboardOption(1, 'Die Datenbank', true, 3)]
    }));
    open();

    expect(text()).toContain('ist betroffen: 3 (75 %)');
    expect(text()).not.toContain('gewählt:');
  });

  function show(shown: DashboardQuestion): void {
    fixture.componentRef.setInput('question', shown);
    fixture.detectChanges();
  }

  function open(): void {
    element<HTMLButtonElement>('.question-header')!.click();
    fixture.detectChanges();
  }

  function element<T extends Element>(selector: string): T | null {
    return fixture.nativeElement.querySelector(selector);
  }

  function text(): string {
    return fixture.nativeElement.textContent ?? '';
  }
});

function question(overrides: Partial<{
  questionId: number; position: number; title: string; text: string;
  type: 'SINGLE_PICK' | 'MULTI_PICK' | 'DECISION';
  answerCount: number; correctCount: number; incorrectCount: number;
  options: DashboardOption[]; positiveCategory: string; negativeCategory: string;
}>): DashboardQuestion {
  return new DashboardQuestion(
    overrides.questionId ?? 42,
    overrides.position ?? 0,
    overrides.title ?? 'Schichtenarchitektur',
    overrides.text ?? 'In welche Richtung darf eine Schicht zugreifen?',
    overrides.type ?? 'SINGLE_PICK',
    overrides.answerCount ?? 11,
    overrides.correctCount ?? 4,
    overrides.incorrectCount ?? 7,
    overrides.options ?? [new DashboardOption(1, 'Nur nach unten', true, 4)],
    overrides.positiveCategory,
    overrides.negativeCategory);
}
