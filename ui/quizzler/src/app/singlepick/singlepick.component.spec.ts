import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SinglepickComponent } from './singlepick.component';
import { QuestionService } from '../services/questionservice';
import { SinglePickQuestion } from '../entities/singlepickquestion';
import { SingePickOption } from '../entities/singlepickoption';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

const QUESTION_ID = 7;
const availableOptions = [1, 2, 3, 4];

describe('SinglepickComponent', () => {
  let fixture: ComponentFixture<SinglepickComponent>;
  let component: SinglepickComponent;

  async function setup(correctOption?: number): Promise<void> {
    TestBed.configureTestingModule({
      imports: [SinglepickComponent],
      providers: [{ provide: QuestionService, useValue: questionServiceReturningOptions() }]
    }).compileComponents();
    fixture = TestBed.createComponent(SinglepickComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('questionId', QUESTION_ID);
    if (correctOption !== undefined) {
      fixture.componentRef.setInput('correctOption', correctOption);
    }
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('render_when_question_loaded_then_all_options_are_displayed', async () => {
    await setup();

    expect(component.singlePickForm).toBeTruthy();
    availableOptions.forEach(id => expect(document.getElementById(`${id}`)).toBeTruthy());
  });

  it('render_default_then_no_option_is_selected', async () => {
    await setup();

    expect(component.singlePickForm.get('selectedOption')?.value).toEqual('');
  });

  it.each(availableOptions)('selectOption_when_clicked_then_form_value_matches', async (optionId) => {
    await setup();

    selectOptionById(optionId.toString());

    expect(component.singlePickForm.get('selectedOption')?.value).toEqual(optionId);
  });

  it.each(availableOptions)('selectOption_when_clicked_then_emits_submit_enabled', async (optionId) => {
    await setup();
    const emitted: boolean[] = [];
    component.isSubmitEnabled.subscribe(value => emitted.push(value));

    selectOptionById(optionId.toString());

    expect(emitted).toEqual([true]);
  });

  it('render_before_any_option_selected_then_submit_stays_disabled', async () => {
    await setup();
    const emitted: boolean[] = [];
    component.isSubmitEnabled.subscribe(value => emitted.push(value));

    expect(emitted).toEqual([]);
    expect(component.singlePickForm.valid).toBeFalsy();
  });

  it.each(availableOptions)('render_when_correct_option_provided_then_displays_correct_and_false_options', async (correctOptionId) => {
    await setup(correctOptionId);

    const correctElement = fixture.debugElement.query(By.css(`#optcontainer-${correctOptionId}`));
    expect(correctElement.classes['correct']).toBeTruthy();
    expect(correctElement.classes['false']).toBeFalsy();
    availableOptions.filter(o => o !== correctOptionId).forEach(o => {
      const falseElement = fixture.debugElement.query(By.css(`#optcontainer-${o}`));
      expect(falseElement.classes['false']).toBeTruthy();
      expect(falseElement.classes['correct']).toBeFalsy();
    });
  });

  it('render_when_evaluated_then_options_are_locked_for_further_selection', async () => {
    await setup(2);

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
