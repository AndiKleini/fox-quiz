import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SinglepickComponent } from './singlepick.component';
import { QuestionService } from '../services/questionservice';
import { SinglePickQuestion } from '../entities/singlepickquestion';
import { SingePickOption } from '../entities/singlepickoption';
import { QuestionAnswer, SinglePickAnswer, noAnswer } from '../entities/questionanswer';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';
import { signal, WritableSignal } from '@angular/core';

const QUESTION_ID = 7;
const availableOptions = [1, 2, 3, 4];

describe('SinglepickComponent', () => {
  let fixture: ComponentFixture<SinglepickComponent>;
  let component: SinglepickComponent;
  let selectedAnswer: WritableSignal<QuestionAnswer>;
  let isCorrect: WritableSignal<boolean>;

  async function setup(): Promise<void> {
    TestBed.configureTestingModule({
      imports: [SinglepickComponent],
      providers: [{ provide: QuestionService, useValue: questionServiceReturningOptions() }]
    }).compileComponents();
    fixture = TestBed.createComponent(SinglepickComponent);
    component = fixture.componentInstance;
    selectedAnswer = signal(noAnswer);
    isCorrect = signal(false);
    fixture.componentRef.setInput('questionId', QUESTION_ID);
    fixture.componentRef.setInput('isCorrect', isCorrect);
    fixture.componentRef.setInput('selectedAnswer', selectedAnswer);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('render_when_question_loaded_then_all_options_are_displayed', async () => {
    await setup();

    expect(component.singlePickForm).toBeTruthy();
    availableOptions.forEach(id => expect(document.getElementById(`${id}`)).toBeTruthy());
    expect(component.singlePickForm.valid).toBeFalsy();
  });

  it('render_default_then_no_option_is_selected', async () => {
    await setup();

    expect(component.singlePickForm.get('selectedOption')?.value).toEqual('');
    expect(selectedAnswer()).toEqual(noAnswer);
  });

  it.each(availableOptions)('selectOption_when_clicked_then_form_value_matches', async (optionId) => {
    await setup();

    selectOptionById(optionId.toString());

    expect(component.singlePickForm.get('selectedOption')?.value).toEqual(optionId);
    expect(selectedAnswer()).toEqual(new SinglePickAnswer(optionId));
  });

  it.each(availableOptions)(
    'selectOption_when_clicked_then_emits_submit_enabled',
    (optionId, done) => {
      setup().then(() => {
      const emitted: boolean[] = [];
      component.isSubmitEnabled.subscribe(
        value => {
          expect(emitted.push(value)).toBeTruthy();
          done();
        });
      }).then(() => {
        selectOptionById(optionId.toString());
        expect(component.singlePickForm.get('selectedOption')?.value).toEqual(optionId);
        expect(selectedAnswer()).toEqual(new SinglePickAnswer(optionId));
      });
  });

  it.each(availableOptions)('render_when_correct_option_provided_with_right_choice_then_displays_correct_and_false_options', async (correctOptionId) => {
    await setup();
    selectOptionById(correctOptionId.toString());

    fixture.componentRef.setInput('correctAnswer', new SinglePickAnswer(correctOptionId));

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const correctElement = fixture.debugElement.query(By.css(`#optcontainer-${correctOptionId}`));
    expect(correctElement.classes['correct']).toBeTruthy();
    expect(correctElement.classes['false']).toBeFalsy();
    availableOptions.filter(o => o !== correctOptionId).forEach(o => {
      const falseElement = fixture.debugElement.query(By.css(`#optcontainer-${o}`));
      expect(falseElement.classes['false']).toBeTruthy();
      expect(falseElement.classes['correct']).toBeFalsy();
    });

    expect(isCorrect()).toEqual(true);
  });

   it.each(availableOptions)('render_when_correct_option_provided_with_wrong_choice_then_displays_correct_and_false_options', async (wrongOptionId) => {
    await setup();
    selectOptionById(wrongOptionId.toString());

    const correctOptionId = wrongOptionId < 4 ? wrongOptionId + 1 : 1;
    fixture.componentRef.setInput('correctAnswer', new SinglePickAnswer(correctOptionId));

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const correctElement = fixture.debugElement.query(By.css(`#optcontainer-${correctOptionId}`));
    expect(correctElement.classes['correct']).toBeTruthy();
    expect(correctElement.classes['false']).toBeFalsy();
    availableOptions.filter(o => o !== correctOptionId).forEach(o => {
      const falseElement = fixture.debugElement.query(By.css(`#optcontainer-${o}`));
      expect(falseElement.classes['false']).toBeTruthy();
      expect(falseElement.classes['correct']).toBeFalsy();
    });

    expect(isCorrect()).toEqual(false);
  });

  it('render_when_evaluated_then_options_are_locked_for_further_selection', async () => {
    const anyOptionId = 2;
    await setup();

    fixture.componentRef.setInput('correctAnswer', new SinglePickAnswer(anyOptionId));

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    availableOptions.forEach(id => {
      const radio = document.getElementById(`${id}`) as HTMLInputElement;
      expect(radio).toBeTruthy();
      expect(radio.disabled).toBeTruthy();
    });
  });

  it('render_when_not_evaluated_then_no_option_is_marked_correct_or_false', async () => {
    await setup();

    availableOptions.forEach(id => {
      const element = fixture.debugElement.query(By.css(`#optcontainer-${id}`));
      expect(element.classes['correct']).toBeFalsy();
      expect(element.classes['false']).toBeFalsy();
    });
  });
});

function questionServiceReturningOptions(): QuestionService {
  return {
    getSinglePickQuestionById: jest.fn().mockReturnValue(of(new SinglePickQuestion(
      QUESTION_ID,
      'Question ES 1',
      'This is the text of a single pick question !',
      [
        new SingePickOption(1, 'Option 1'),
        new SingePickOption(2, 'Option 2'),
        new SingePickOption(3, 'Option 3'),
        new SingePickOption(4, 'Option 4')
      ])))
  } as unknown as QuestionService;
}

function selectOptionById(id: string) {
  const radio = document.getElementById(id);
  expect(radio).toBeTruthy();
  radio?.click();
}
