import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { By } from '@angular/platform-browser';

import { QuizAttemptStepComponent } from './quiz-attempt-step.component';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { MultipickComponent } from '../multipick/multipick.component';
import { DecisionComponent } from '../decision/decision.component';
import { QuestionService } from '../services/questionservice';
import { QuizAttemptService } from '../services/quiz-attemptservice';
import { SinglePickQuestion } from '../entities/singlepickquestion';
import { QuestionOption } from '../entities/questionoption';
import { MultiPickQuestion } from '../entities/multipickquestion';
import { DecisionQuestion } from '../entities/decisionquestion';
import { Answer } from '../entities/answer';
import { SinglePickAnswer, noAnswer } from '../entities/questionanswer';
import { QuizAttempt } from '../entities/quizattempt';
import { QuestionDescriptor } from '../entities/questiondescriptor';
import { describe, it, expect, jest } from '@jest/globals';

const SESSION_ID = '33d24a21-3f56-42c6-a959-6567ca56139e';
const ATTEMPT_ID = 'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee';
const QUESTION_ID = 42;
const NEXT_QUESTION_ID = 43;
const QUESTION_IDS = [QUESTION_ID, NEXT_QUESTION_ID];
const QUESTION_DESCRIPTORS = QUESTION_IDS.map(id => new QuestionDescriptor(id, 'SINGLE_PICK'));
const SELECTED_OPTION_ID = 2;
const OTHER_OPTION_ID = 3;
const NOW = '2026-05-28T10:00:00Z';

describe('QuizAttemptStepComponent', () => {
  let fixture: ComponentFixture<QuizAttemptStepComponent>;
  let component: QuizAttemptStepComponent;
  let mockRouter: { navigate: jest.MockedObject<Router>['navigate'] };
  let mockQuizAttemptService: { createAttempt: jest.Mock; submitAnswer: jest.Mock; getAttempt: jest.Mock };

  async function setup(attempt: Observable<QuizAttempt> = of(
    new QuizAttempt(ATTEMPT_ID, SESSION_ID, false, QUESTION_DESCRIPTORS))): Promise<void> {
    mockRouter = { navigate: jest.fn() };
    mockQuizAttemptService = {
      createAttempt: jest.fn(),
      submitAnswer: jest.fn().mockReturnValue(of(answerWithCorrectOption(OTHER_OPTION_ID))),
      getAttempt: jest.fn().mockReturnValue(attempt)
    };
    TestBed.configureTestingModule({
      imports: [QuizAttemptStepComponent],
      providers: [
        { provide: QuestionService, useValue: questionServiceReturningOptions() },
        { provide: QuizAttemptService, useValue: mockQuizAttemptService },
        { provide: Router, useValue: mockRouter },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({
                sessionId: SESSION_ID,
                attemptId: ATTEMPT_ID,
                questionId: QUESTION_ID.toString()
              })
            }
          }
        }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(QuizAttemptStepComponent);
    component = fixture.componentInstance;
    await settle();
  }

  /**
   * The child resolves its question through `toObservable` -> `switchMap` -> `toSignal`, which
   * needs an effect flush before the options exist in the DOM. One `detectChanges` is not enough.
   */
  async function settle(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  it('render_when_route_params_present_then_component_state_pristine', async () => {
    await setup();

    expect(queryChild().questionId()).toEqual(QUESTION_ID);
    expect(querySubmitOnNextButton().disabled).toBeTruthy();
    expect(querySubmitOnNextButton().textContent?.trim()).toEqual('Submit');
    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledTimes(1);
    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledWith(SESSION_ID, ATTEMPT_ID);
  });

  it('render_when_question_is_a_multi_pick_question_then_the_multi_pick_component_is_rendered', async () => {
    await setup(of(new QuizAttempt(ATTEMPT_ID, SESSION_ID, false,
      [new QuestionDescriptor(QUESTION_ID, 'MULTI_PICK')])));

    expect(fixture.debugElement.query(By.directive(SinglepickComponent))).toBeNull();
    const multipick = fixture.debugElement.query(By.directive(MultipickComponent));
    expect(multipick).toBeTruthy();
    expect((multipick.componentInstance as MultipickComponent).questionId()).toEqual(QUESTION_ID);
  });

  it('render_when_question_is_a_decision_question_then_the_decision_component_is_rendered', async () => {
    await setup(of(new QuizAttempt(ATTEMPT_ID, SESSION_ID, false,
      [new QuestionDescriptor(QUESTION_ID, 'DECISION')])));

    expect(fixture.debugElement.query(By.directive(SinglepickComponent))).toBeNull();
    const decision = fixture.debugElement.query(By.directive(DecisionComponent));
    expect(decision).toBeTruthy();
    expect((decision.componentInstance as DecisionComponent).questionId()).toEqual(QUESTION_ID);
  });

  it('selectOption_when_option_selected_then_component_state_ready_for_submission', async () => {
    await setup();

    selectOption(SELECTED_OPTION_ID);

    expect(querySubmitOnNextButton().disabled).toBeFalsy();
    expect(component.selectedAnswer()).toEqual(new SinglePickAnswer(SELECTED_OPTION_ID));
    expect(component.isSubmitEnabled()).toBe(true);
  });

  it('ngOnInit_when_get_throws_then_redirects_to_error', async () => {
    await setup(throwError(() => ({ message: 'boom' })));

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('submit_when_button_clicked_correct_answer_then_component_state_correct_evaluation_state', async () => {
    await setup();
    mockQuizAttemptService.submitAnswer.mockReturnValue(of(answerWithCorrectOption(SELECTED_OPTION_ID)));
    selectOption(SELECTED_OPTION_ID);

    querySubmitOnNextButton().click();
    await settle();

    expect(mockQuizAttemptService.submitAnswer).toHaveBeenCalledWith(
      SESSION_ID, ATTEMPT_ID, QUESTION_ID, [SELECTED_OPTION_ID]);
    
    expect(queryChild().correctAnswer()).toEqual(new SinglePickAnswer(SELECTED_OPTION_ID));
    expect(querySubmitOnNextButton().textContent?.trim()).toEqual('✓ Next');
    expect(querySubmitOnNextButton().className).toContain('btn-success');
    expect(component.selectedAnswer()).toEqual(new SinglePickAnswer(SELECTED_OPTION_ID));
    expect(component.isCorrect()).toBe(true);
    expect(component.isEvaluated()).toBe(true);
  });


  it('submit_when_answer_is_wrong_then_component_state_wrong_evaluation_state', async () => {
    await setup();
    mockQuizAttemptService.submitAnswer.mockReturnValue(of(answerWithCorrectOption(OTHER_OPTION_ID)));
    selectOption(SELECTED_OPTION_ID);

    querySubmitOnNextButton().click();
    await settle();

    expect(mockQuizAttemptService.submitAnswer).toHaveBeenCalledWith(
      SESSION_ID, ATTEMPT_ID, QUESTION_ID, [SELECTED_OPTION_ID]);
    expect(queryChild().correctAnswer()).toEqual(new SinglePickAnswer(OTHER_OPTION_ID));
    expect(querySubmitOnNextButton().textContent?.trim()).toEqual('✗ Next');
    expect(querySubmitOnNextButton().className).toContain('btn-danger');
    expect(component.selectedAnswer()).toEqual(new SinglePickAnswer(SELECTED_OPTION_ID));
    expect(component.isCorrect()).toBe(false);
    expect(component.isEvaluated()).toBe(true);
  });

  it('submit_when_post_throws_then_redirects_to_error', async () => {
    await setup();
    mockQuizAttemptService.submitAnswer.mockReturnValue(throwError(() => ({ message: 'boom' })));

    component.submit();

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('onNext_when_clicked_then_navigates_to_the_next_question_without_calling_the_api', async () => {
    await setup();
    submitCurrentQuestion(SELECTED_OPTION_ID);

    querySubmitOnNextButton().click();
    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith(
      ['/quiz-session', SESSION_ID, 'attempt', ATTEMPT_ID, 'question', NEXT_QUESTION_ID]);
    expect(queryChild().questionId()).toEqual(NEXT_QUESTION_ID);
    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledTimes(1);
  });

  it('onNext_when_clicked_then_component_is_in_pristine_state', async () => {
    await setup();
    submitCurrentQuestion(SELECTED_OPTION_ID);

    querySubmitOnNextButton().click();
    fixture.detectChanges();

    expect(querySubmitOnNextButton().disabled).toBeTruthy();
    expect(querySubmitOnNextButton().textContent?.trim()).toEqual('Submit');
    expect(component.selectedAnswer()).toEqual(noAnswer);
    expect(component.isCorrect()).toBeFalsy();
    expect(component.isEvaluated()).toBeFalsy();
  });

  it('onNext_when_current_question_is_the_last_then_navigates_to_final_step', async () => {
    await setup();
    // walk from the first question to the last one
    submitCurrentQuestion(SELECTED_OPTION_ID);
    querySubmitOnNextButton().click();
    await settle();
    // a different option: re-clicking the one already checked fires no change event
    submitCurrentQuestion(OTHER_OPTION_ID);

    querySubmitOnNextButton().click();

    expect(mockRouter.navigate).toHaveBeenCalledWith(
      ['/quiz-session', SESSION_ID, 'attempt', ATTEMPT_ID]);
  });

  /**
   * Picks an option in the rendered child. That is what feeds the shared `selectedAnswer`
   * signal and emits `isSubmitEnabled`, so the button only becomes clickable this way.
   */
  function selectOption(optionId: number): void {
    const radio = fixture.nativeElement.querySelector(`input[id="${optionId}"]`) as HTMLInputElement;
    expect(radio).toBeTruthy();
    radio.click();
    fixture.detectChanges();
  }

  /** Selects an option and clicks the button while it still reads "Submit". */
  function submitCurrentQuestion(optionId: number): void {
    selectOption(optionId);
    querySubmitOnNextButton().click();
    fixture.detectChanges();
    // The child's effect writes `isCorrect` during the flush above, and `buttonLabel`/`buttonClass`
    // are plain getters rather than computed signals, so the view needs a further pass to show it.
    fixture.detectChanges();
  }

  function queryChild(): SinglepickComponent {
    return fixture.debugElement.query(By.directive(SinglepickComponent)).componentInstance as SinglepickComponent;
  }

  function querySubmitOnNextButton(): HTMLButtonElement {
    return fixture.debugElement.query(By.css('[testid="submit-next-button"]')).nativeElement as HTMLButtonElement;
  }
});

function answerWithCorrectOption(correctOptionId: number): Answer {
  return new Answer(1, ATTEMPT_ID, QUESTION_ID, [SELECTED_OPTION_ID], [correctOptionId], NOW);
}

function questionServiceReturningOptions(): QuestionService {
  return {
    getMultiPickQuestionById: jest.fn().mockReturnValue(of(new MultiPickQuestion(
      QUESTION_ID,
      'Question ES 2',
      'This is the text of a multi pick question !',
      2,
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ]))),
    getSinglePickQuestionById: jest.fn().mockReturnValue(of(new SinglePickQuestion(
      QUESTION_ID,
      'Question ES 1',
      'This is the text of a single pick question !',
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ]))),
    getDecisionQuestionById: jest.fn().mockReturnValue(of(new DecisionQuestion(
      QUESTION_ID,
      'Question ES 3',
      'This is the text of a decision question !',
      'Fits',
      'Not a fit',
      [
        new QuestionOption(1, 'Option 1'),
        new QuestionOption(2, 'Option 2'),
        new QuestionOption(3, 'Option 3'),
        new QuestionOption(4, 'Option 4')
      ])))
  } as unknown as QuestionService;
}
