import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DecisionComponent } from './decision.component';
import { QuestionService } from '../services/questionservice';
import { DecisionQuestion } from '../entities/decisionquestion';
import { QuestionOption } from '../entities/questionoption';
import { DecisionAnswer, DecisionCategory, QuestionAnswer, noAnswer } from '../entities/questionanswer';
import { DebugElement, signal, WritableSignal } from '@angular/core';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

const QUESTION_ID = 11;
const POSITIVE_CATEGORY = 'Refactoring';
const NEGATIVE_CATEGORY = 'Not a refactoring';
const availableOptions = [1, 2, 3, 4];
/** The options of the positive category, as the evaluation delivers them. */
const SOLUTION = [1, 2];

describe('DecisionComponent', () => {
  let fixture: ComponentFixture<DecisionComponent>;
  let component: DecisionComponent;
  let selectedAnswer: WritableSignal<QuestionAnswer>;
  let isCorrect: WritableSignal<boolean>;
  let submitEnabledEmissions: boolean[];

  async function setup(): Promise<void> {
    TestBed.configureTestingModule({
      imports: [DecisionComponent],
      providers: [{ provide: QuestionService, useValue: questionServiceReturningOptions() }]
    }).compileComponents();
    fixture = TestBed.createComponent(DecisionComponent);
    component = fixture.componentInstance;
    selectedAnswer = signal(noAnswer);
    isCorrect = signal(false);
    submitEnabledEmissions = [];
    fixture.componentRef.setInput('questionId', QUESTION_ID);
    fixture.componentRef.setInput('isCorrect', isCorrect);
    fixture.componentRef.setInput('selectedAnswer', selectedAnswer);
    component.isSubmitEnabled.subscribe(value => submitEnabledEmissions.push(value));
    await settle();
  }

  /**
   * The question is resolved through `toObservable` -> `switchMap` -> `toSignal`, which needs an
   * effect flush before the options exist in the DOM. One `detectChanges` is not enough.
   */
  async function settle(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('render_when_decision_question_default_state', async () => {
    await setup();

    availableOptions.forEach(id => {
      expect(categoryRadio(id, 'POSITIVE').type).toEqual('radio');
      expect(categoryRadio(id, 'POSITIVE').checked).toBe(false);
      expect(categoryRadio(id, 'NEGATIVE').checked).toBe(false);
      expect(categoryLabelText(id, 'POSITIVE')).toContain(POSITIVE_CATEGORY);
      expect(categoryLabelText(id, 'NEGATIVE')).toContain(NEGATIVE_CATEGORY);
      expect(optionContainer(id).classes['correct']).toBeFalsy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    const question = component.decisionQuestion();
    expect(Object.keys(question ?? {})).not.toContain('correctOptionIds');
    expect(selectionHintText()).toContain(`${availableOptions.length} of ${availableOptions.length} still unclassified`);
    expect(lastSubmitEnabled()).toBe(false);
  });

  it('choose_when_options_are_still_unmapped_then_submit_stays_disabled', async () => {
    await setup();

    choose(1, 'POSITIVE');
    choose(2, 'POSITIVE');
    choose(3, 'NEGATIVE');

    expect(lastSubmitEnabled()).toBe(false);
    expect(selectedAnswer()).toEqual(new DecisionAnswer([[1, 'POSITIVE'], [2, 'POSITIVE'], [3, 'NEGATIVE']]));
  });

  it('choose_when_every_option_is_mapped_then_submit_is_enabled', async () => {
    await setup();

    mapAll();

    expect(lastSubmitEnabled()).toBe(true);
    expect(selectedAnswer().toOptionIds()).toEqual(SOLUTION);
  });

  it('choose_when_the_category_of_an_option_is_changed_then_the_other_options_stay_untouched', async () => {
    await setup();
    mapAll();

    choose(1, 'NEGATIVE');

    expect(categoryRadio(1, 'NEGATIVE').checked).toBe(true);
    expect(categoryRadio(1, 'POSITIVE').checked).toBe(false);
    expect(categoryRadio(2, 'POSITIVE').checked).toBe(true);
    expect(selectedAnswer().toOptionIds()).toEqual([2]);
    // still complete - a changed decision never unmaps an option
    expect(lastSubmitEnabled()).toBe(true);
  });

  it('evaluate_when_every_decision_is_right_then_the_answer_is_correct', async () => {
    await setup();
    mapAll();

    await evaluateWith(SOLUTION);

    availableOptions.forEach(id => {
      expect(optionContainer(id).classes['correct']).toBeTruthy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    expect(isCorrect()).toBe(true);
  });

  it('evaluate_when_one_decision_is_wrong_then_the_whole_answer_is_incorrect', async () => {
    await setup();
    mapAll();

    // option 3 belongs to the positive category as well, so its decision was wrong
    await evaluateWith([1, 2, 3]);

    expect(optionContainer(3).classes['false']).toBeTruthy();
    expect(optionContainer(3).classes['correct']).toBeFalsy();
    [1, 2, 4].forEach(id => expect(optionContainer(id).classes['correct']).toBeTruthy());
    expect(isCorrect()).toBe(false);
  });

  it('evaluate_marks_the_correct_category_of_every_option', async () => {
    await setup();
    mapAll();

    await evaluateWith(SOLUTION);

    SOLUTION.forEach(id => {
      expect(categoryOption(id, 'POSITIVE').classes['solution']).toBeTruthy();
      expect(categoryOption(id, 'NEGATIVE').classes['solution']).toBeFalsy();
    });
    availableOptions.filter(id => !SOLUTION.includes(id)).forEach(id => {
      expect(categoryOption(id, 'NEGATIVE').classes['solution']).toBeTruthy();
      expect(categoryOption(id, 'POSITIVE').classes['solution']).toBeFalsy();
    });
  });

  it('evaluate_when_evaluated_then_the_mapping_can_no_longer_be_changed', async () => {
    await setup();
    mapAll();

    await evaluateWith(SOLUTION);

    availableOptions.forEach(id => {
      expect(categoryRadio(id, 'POSITIVE').disabled).toBeTruthy();
      expect(categoryRadio(id, 'NEGATIVE').disabled).toBeTruthy();
      expect(optionContainer(id).classes['locked']).toBeTruthy();
    });
    choose(4, 'POSITIVE');
    expect(selectedAnswer().toOptionIds()).toEqual(SOLUTION);
  });

  it('evaluate_when_no_option_belongs_to_the_positive_category_then_declining_all_is_correct', async () => {
    await setup();
    availableOptions.forEach(id => choose(id, 'NEGATIVE'));

    await evaluateWith([]);

    expect(isCorrect()).toBe(true);
    availableOptions.forEach(id => expect(optionContainer(id).classes['correct']).toBeTruthy());
  });

  function categoryRadio(optionId: number, category: DecisionCategory): HTMLInputElement {
    const radio = fixture.nativeElement
      .querySelector(`input[id="${optionId}-${category}"]`) as HTMLInputElement;
    expect(radio).toBeTruthy();
    return radio;
  }

  function categoryOption(optionId: number, category: DecisionCategory): DebugElement {
    return fixture.debugElement.query(By.css(`label[for="${optionId}-${category}"]`));
  }

  function categoryLabelText(optionId: number, category: DecisionCategory): string {
    return (categoryOption(optionId, category).nativeElement as HTMLElement).textContent ?? '';
  }

  function optionContainer(optionId: number): DebugElement {
    return fixture.debugElement.query(By.css(`#optcontainer-${optionId}`));
  }

  function selectionHintText(): string {
    return (fixture.nativeElement.querySelector('.selection-hint') as HTMLElement).textContent ?? '';
  }

  function choose(optionId: number, category: DecisionCategory): void {
    categoryRadio(optionId, category).click();
    fixture.detectChanges();
  }

  /** Maps every option, putting the options of {@link SOLUTION} into the positive category. */
  function mapAll(): void {
    availableOptions.forEach(id => choose(id, SOLUTION.includes(id) ? 'POSITIVE' : 'NEGATIVE'));
  }

  async function evaluateWith(positiveOptionIds: number[]): Promise<void> {
    fixture.componentRef.setInput(
      'correctAnswer',
      new DecisionAnswer(positiveOptionIds.map(optionId => [optionId, 'POSITIVE'] as const)));
    await settle();
  }

  function lastSubmitEnabled(): boolean | undefined {
    return submitEnabledEmissions[submitEnabledEmissions.length - 1];
  }
});

function questionServiceReturningOptions(): QuestionService {
  return {
    getDecisionQuestionById: jest.fn().mockReturnValue(of(new DecisionQuestion(
      QUESTION_ID,
      'Refactoring or Not?',
      'Decide for each of the following changes whether it is a refactoring.',
      POSITIVE_CATEGORY,
      NEGATIVE_CATEGORY,
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ])))
  } as unknown as QuestionService;
}
