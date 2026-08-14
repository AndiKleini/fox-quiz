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
const POSITIVE_CATEGORY = 'Not a refactoring';'Refactoring';
const NEGATIVE_CATEGORY = 'Refactoring';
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
      expect(decisionButton(id, 'POSITIVE').classList.contains('active')).toBe(false);
      expect(decisionButton(id, 'NEGATIVE').classList.contains('active')).toBe(false);
      expect(decisionButton(id, 'POSITIVE').textContent).toContain(POSITIVE_CATEGORY);
      expect(decisionButton(id, 'NEGATIVE').textContent).toContain(NEGATIVE_CATEGORY);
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

    mapAllFor(SOLUTION);

    expect(lastSubmitEnabled()).toBe(true);
    expect(selectedAnswer().toOptionIds()).toEqual(SOLUTION);
  })
  it('choose_when_the_category_of_an_option_is_changed_then_the_other_options_stay_untouched', async () => {
    await setup();
    mapAllFor(SOLUTION);

    choose(1, 'NEGATIVE');

    expect(decisionButton(1, 'NEGATIVE').classList.contains('active')).toBe(true);
    expect(decisionButton(1, 'POSITIVE').classList.contains('active')).toBe(false);
    expect(decisionButton(2, 'POSITIVE').classList.contains('active')).toBe(true);

    expect(selectedAnswer().toOptionIds()).toEqual([2]);
    // still complete - a changed decision never unmaps an option
    expect(lastSubmitEnabled()).toBe(true);
  });

  it('evaluate_when_every_decision_is_right_then_the_answer_is_correct', async () => {
    await setup();
    mapAllFor(SOLUTION);

    await evaluateWith(SOLUTION);

    availableOptions.forEach(id => {
      expect(optionContainer(id).classes['correct']).toBeTruthy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    expect(isCorrect()).toBe(true);
  });

  it('evaluate_when_one_decision_is_wrong_then_the_whole_answer_is_incorrect', async () => {
    await setup();
    mapAllFor(SOLUTION);
    const wrongSelection = 3;

    // option 3 belongs to the positive category as well, so its decision was wrong
    await evaluateWith([...SOLUTION, wrongSelection]);

    let option;
    availableOptions.filter(id => SOLUTION.includes(id)).forEach(id => {
      option = optionItem(id);
      expect(option.classList.contains('locked')).toBe(true);
      expect(option.classList.contains('correct')).toBe(true);
      expect(option.classList.contains('false')).toBe(false);
    });

    option = optionItem(4);
    expect(option.classList.contains('locked')).toBe(true);
    expect(option.classList.contains('correct')).toBe(true);
    expect(option.classList.contains('false')).toBe(false);


    option = optionItem(wrongSelection);
    expect(option.classList.contains('locked')).toBe(true);
    expect(option.classList.contains('correct')).toBe(false);
    expect(option.classList.contains('false')).toBe(true);
    expect(isCorrect()).toBe(false);
  });

  it('evaluate_all_selections_are_correct', async () => {
    await setup();
    mapAllFor(SOLUTION);

    await evaluateWith(SOLUTION);

    let option;
    availableOptions.forEach(id => {
      option = optionItem(id);
      expect(option.classList.contains('locked')).toBe(true);
      expect(option.classList.contains('correct')).toBe(true);
      expect(option.classList.contains('false')).toBe(false);
    });
    expect(selectedAnswer().toOptionIds()).toEqual(SOLUTION);
  });

  it('evaluate_when_no_option_belongs_to_the_positive_category_then_declining_all_is_correct', async () => {
    await setup();
    availableOptions.forEach(id => choose(id, 'NEGATIVE'));

    await evaluateWith([]);

    expect(isCorrect()).toBe(true);
    availableOptions.forEach(id => expect(optionItem(id).classList.contains('correct')).toBeTruthy());
  });

  function decisionButton(optionId: number, category: DecisionCategory): HTMLButtonElement {
    return fixture.nativeElement
      .querySelector(`button[data-testid="${optionId}"][data-category="${category}"]`) as HTMLButtonElement;
  }

  function optionItem(optionId: number): HTMLDivElement {
    return fixture.nativeElement.querySelector(`#optcontainer-${optionId}`) as HTMLDivElement;
  }

  function optionContainer(optionId: number): DebugElement {
    return fixture.debugElement.query(By.css(`#optcontainer-${optionId}`));
  }

  function selectionHintText(): string {
    return (fixture.nativeElement.querySelector('.selection-hint') as HTMLElement).textContent ?? '';
  }

  function choose(optionId: number, category: DecisionCategory): void {
    decisionButton(optionId, category).click();
    fixture.detectChanges();
  }

  /** Maps every option, putting the options of {@link SOLUTION} into the positive category. */
  function mapAll(): void {
    availableOptions.forEach(id => choose(id, SOLUTION.includes(id) ? 'POSITIVE' : 'NEGATIVE'));
  }

  function mapAllFor(solution: number[]): void {
    availableOptions.forEach(id => choose(id, solution.includes(id) ? 'POSITIVE' : 'NEGATIVE'));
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

function newFunction(): number {
  return 3;
}

function questionServiceReturningOptions(): QuestionService {
  return {
    getDecisionQuestionById: jest.fn().mockReturnValue(of(new DecisionQuestion(
      QUESTION_ID,
      'Refactoring or Not?',
      'Decide for each of the following changes whether it is a refactoring.',
      NEGATIVE_CATEGORY,
      POSITIVE_CATEGORY,
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ])))
  } as unknown as QuestionService;
}
