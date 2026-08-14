import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MultipickComponent } from './multipick.component';
import { QuestionService } from '../services/questionservice';
import { MultiPickQuestion } from '../entities/multipickquestion';
import { QuestionOption } from '../entities/questionoption';
import { MultiPickAnswer, QuestionAnswer, noAnswer } from '../entities/questionanswer';
import { DebugElement, signal, WritableSignal } from '@angular/core';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

const QUESTION_ID = 9;
const REQUIRED_OPTION_COUNT = 2;
const availableOptions = [1, 2, 3, 4];

describe('MultipickComponent', () => {
  let fixture: ComponentFixture<MultipickComponent>;
  let component: MultipickComponent;
  let selectedAnswer: WritableSignal<QuestionAnswer>;
  let isCorrect: WritableSignal<boolean>;
  let submitEnabledEmissions: boolean[];

  async function setup(): Promise<void> {
    TestBed.configureTestingModule({
      imports: [MultipickComponent],
      providers: [{ provide: QuestionService, useValue: questionServiceReturningOptions() }]
    }).compileComponents();
    fixture = TestBed.createComponent(MultipickComponent);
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

  it('render_when_multipick_questions_default_state', async () => {
    await setup();

    availableOptions.forEach(id => expect(optionCheckbox(id).type).toEqual('checkbox'));
    const question = component.multiPickQuestion();
    expect(Object.keys(question ?? {})).not.toContain('correctOptionId');
    expect(Object.keys(question ?? {})).not.toContain('correctOptionIds');
    expect(question?.correctOptionCount).toEqual(REQUIRED_OPTION_COUNT);
    availableOptions.forEach(id => {
      expect(optionContainer(id).classes['correct']).toBeFalsy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    expect(selectionHintText()).toContain(`Select ${REQUIRED_OPTION_COUNT} of ${availableOptions.length} options`);
  });

  it('selectOption_when_required_number_is_selected_then_remaining_options_are_locked_and_submit_is_enabled', async () => {
    await setup();

    toggleOption(1);
    toggleOption(2);
    // the remaining options are already locked -> 
    // the attempt to select them should not change the selection
    toggleOption(3);
    toggleOption(4);

    expect(optionCheckbox(3).disabled).toBeTruthy();
    expect(optionCheckbox(4).disabled).toBeTruthy();
    expect(optionContainer(3).classes['locked']).toBeTruthy();
    expect(optionContainer(4).classes['locked']).toBeTruthy();
    expect(optionCheckbox(1).disabled).toBeFalsy();
    expect(optionCheckbox(2).disabled).toBeFalsy();
    expect(selectedAnswer()).toEqual(new MultiPickAnswer([1, 2]));
    expect(lastSubmitEnabled()).toBe(true);
  });

  it('deselectOption_when_limit_was_reached_then_remaining_options_are_selectable_again', async () => {
    await setup();
    toggleOption(1);
    toggleOption(2);

    toggleOption(1);

    expect(optionCheckbox(3).disabled).toBeFalsy();
    expect(optionCheckbox(4).disabled).toBeFalsy();
    expect(selectedAnswer()).toEqual(new MultiPickAnswer([2]));
    expect(lastSubmitEnabled()).toBe(false);
  });

  it('evaluate_correct_answer', async () => {
    await setup();
    toggleOption(1);
    toggleOption(2);

    await evaluateWith([2, 1]);

    const correctOptionIds = [2, 1];
    correctOptionIds.forEach(id => {
      expect(optionContainer(id).classes['correct']).toBeTruthy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    availableOptions.filter(id => !correctOptionIds.includes(id)).forEach(id => {
      expect(optionContainer(id).classes['false']).toBeTruthy();
      expect(optionContainer(id).classes['correct']).toBeFalsy();
    });
    expect(isCorrect()).toBe(true);
  });

  it('evaluate_wrong_answer', async () => {
    await setup();
    toggleOption(1);
    toggleOption(2);

    await evaluateWith([1, 3]);

    const correctOptionIds = [1, 3];
    correctOptionIds.forEach(id => {
      expect(optionContainer(id).classes['correct']).toBeTruthy();
      expect(optionContainer(id).classes['false']).toBeFalsy();
    });
    availableOptions.filter(id => !correctOptionIds.includes(id)).forEach(id => {
      expect(optionContainer(id).classes['false']).toBeTruthy();
      expect(optionContainer(id).classes['correct']).toBeFalsy();
    });
    expect(isCorrect()).toBe(false);
  });

  it('evaluate_partially_wrong_answer', async () => {
    await setup();
    toggleOption(1);
    toggleOption(2);

    await evaluateWith([1, 2, 3]);

    expect(isCorrect()).toBe(false);
  });

  it('evaluate_when_evaluated_then_the_selection_can_no_longer_be_changed', async () => {
    await setup();
    toggleOption(1);
    toggleOption(2);

    await evaluateWith([1, 2]);

    availableOptions.forEach(id => expect(optionCheckbox(id).disabled).toBeTruthy());
    toggleOption(4);
    expect(selectedAnswer()).toEqual(new MultiPickAnswer([1, 2]));
  });

  function optionCheckbox(optionId: number): HTMLInputElement {
    const checkbox = fixture.nativeElement.querySelector(`input[id="${optionId}"]`) as HTMLInputElement;
    expect(checkbox).toBeTruthy();
    return checkbox;
  }

  function optionContainer(optionId: number): DebugElement {
    return fixture.debugElement.query(By.css(`#optcontainer-${optionId}`));
  }

  function selectionHintText(): string {
    return (fixture.nativeElement.querySelector('.selection-hint') as HTMLElement).textContent ?? '';
  }

  function toggleOption(optionId: number): void {
    optionCheckbox(optionId).click();
    fixture.detectChanges();
  }

  async function evaluateWith(correctOptionIds: number[]): Promise<void> {
    fixture.componentRef.setInput('correctAnswer', new MultiPickAnswer(correctOptionIds));
    await settle();
  }

  function lastSubmitEnabled(): boolean | undefined {
    return submitEnabledEmissions[submitEnabledEmissions.length - 1];
  }
});

function questionServiceReturningOptions(): QuestionService {
  return {
    getMultiPickQuestionById: jest.fn().mockReturnValue(of(new MultiPickQuestion(
      QUESTION_ID,
      'Question ES 2',
      'This is the text of a multi pick question !',
      REQUIRED_OPTION_COUNT,
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ])))
  } as unknown as QuestionService;
}
