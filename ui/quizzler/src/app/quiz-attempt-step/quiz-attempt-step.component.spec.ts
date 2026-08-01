import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { By } from '@angular/platform-browser';

import { QuizAttemptStepComponent } from './quiz-attempt-step.component';
import { SinglepickComponent } from '../singlepick/singlepick.component';
import { QuestionService } from '../services/questionservice';
import { QuizAttemptService } from '../services/quiz-attemptservice';
import { SinglePickQuestion } from '../entities/singlepickquestion';
import { SingePickOption } from '../entities/singlepickoption';
import { Answer } from '../entities/answer';
import { QuizAttempt } from '../entities/quizattempt';

const SESSION_ID = '33d24a21-3f56-42c6-a959-6567ca56139e';
const ATTEMPT_ID = 'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee';
const QUESTION_ID = 42;
const NEXT_QUESTION_ID = 43;
const QUESTION_IDS = [QUESTION_ID, NEXT_QUESTION_ID];
// The component posts this option id; it is currently hard coded in submit().
const SUBMITTED_OPTION_ID = 1;
const OTHER_OPTION_ID = 2;
const NOW = '2026-05-28T10:00:00Z';

describe('QuizAttemptStepComponent', () => {
  let fixture: ComponentFixture<QuizAttemptStepComponent>;
  let component: QuizAttemptStepComponent;
  let mockRouter: { navigate: jest.Mock };
  let mockQuizAttemptService: { createAttempt: jest.Mock; submitAnswer: jest.Mock; getAttempt: jest.Mock };

  function setup(attempt: Observable<QuizAttempt> = of(
    new QuizAttempt(ATTEMPT_ID, SESSION_ID, false, QUESTION_IDS))): void {
    mockRouter = { navigate: jest.fn().mockResolvedValue(true) };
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
    fixture.detectChanges();
  }

  it('render_when_route_params_present_then_passes_question_id_to_child', () => {
    setup();

    expect(queryChild().questionId()).toEqual(QUESTION_ID);
  });

  it('render_before_option_selected_then_button_is_a_disabled_submit', () => {
    setup();

    expect(queryButton().disabled).toBeTruthy();
    expect(queryButton().textContent?.trim()).toEqual('Submit');
  });

  it('onSubmitEnabled_when_child_reports_a_valid_selection_then_button_is_enabled', () => {
    setup();

    enableSubmit();

    expect(queryButton().disabled).toBeFalsy();
  });

  it('ngOnInit_when_component_loads_then_fetches_the_attempt_once', () => {
    setup();

    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledTimes(1);
    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledWith(SESSION_ID, ATTEMPT_ID);
  });

  it('ngOnInit_when_attempt_is_completed_then_navigates_to_final_route', () => {
    setup(of(new QuizAttempt(ATTEMPT_ID, SESSION_ID, true, QUESTION_IDS)));

    expect(mockRouter.navigate).toHaveBeenCalledWith(
      ['/quiz-session', SESSION_ID, 'attempt', ATTEMPT_ID]);
  });

  it('ngOnInit_when_get_throws_then_redirects_to_error', () => {
    setup(throwError(() => ({ message: 'boom' })));

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('submit_when_button_clicked_then_posts_the_answer_for_the_current_question', () => {
    setup();
    enableSubmit();

    queryButton().click();

    expect(mockQuizAttemptService.submitAnswer).toHaveBeenCalledWith(
      SESSION_ID, ATTEMPT_ID, QUESTION_ID, SUBMITTED_OPTION_ID);
  });

  it('submit_when_answer_arrives_then_passes_correct_option_to_child', () => {
    setup();
    enableSubmit();

    queryButton().click();
    fixture.detectChanges();

    expect(queryChild().correctOption()).toEqual(OTHER_OPTION_ID);
  });

  it('submit_when_answer_is_correct_then_button_offers_next_in_success_style', () => {
    setup();
    mockQuizAttemptService.submitAnswer.mockReturnValue(of(answerWithCorrectOption(SUBMITTED_OPTION_ID)));
    enableSubmit();

    queryButton().click();
    fixture.detectChanges();

    expect(queryButton().textContent?.trim()).toEqual('✓ Next');
    expect(queryButton().className).toContain('btn-success');
  });

  it('submit_when_answer_is_wrong_then_button_offers_next_in_danger_style', () => {
    setup();
    enableSubmit();

    queryButton().click();
    fixture.detectChanges();

    expect(queryButton().textContent?.trim()).toEqual('✗ Next');
    expect(queryButton().className).toContain('btn-danger');
  });

  it('submit_when_post_throws_then_redirects_to_error', () => {
    setup();
    mockQuizAttemptService.submitAnswer.mockReturnValue(throwError(() => ({ message: 'boom' })));

    component.submit();

    expect(mockRouter.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('onNext_when_clicked_then_navigates_to_the_next_question_without_calling_the_api', () => {
    setup();
    submitCurrentQuestion();

    queryButton().click();
    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith(
      ['/quiz-session', SESSION_ID, 'attempt', ATTEMPT_ID, 'question', NEXT_QUESTION_ID]);
    expect(queryChild().questionId()).toEqual(NEXT_QUESTION_ID);
    expect(mockQuizAttemptService.getAttempt).toHaveBeenCalledTimes(1);
  });

  it('onNext_when_clicked_then_button_falls_back_to_a_disabled_submit', () => {
    setup();
    submitCurrentQuestion();

    queryButton().click();
    fixture.detectChanges();

    expect(queryButton().disabled).toBeTruthy();
    expect(queryButton().textContent?.trim()).toEqual('Submit');
  });

  it('onNext_when_current_question_is_the_last_then_navigates_to_final_route', () => {
    setup();
    // walk from the first question to the last one
    submitCurrentQuestion();
    queryButton().click();
    fixture.detectChanges();
    submitCurrentQuestion();

    queryButton().click();

    expect(mockRouter.navigate).toHaveBeenCalledWith(
      ['/quiz-session', SESSION_ID, 'attempt', ATTEMPT_ID]);
  });

  /** Reports a valid selection from the child, which is what enables the button. */
  function enableSubmit(): void {
    queryChild().isSubmitEnabled.emit(true);
    fixture.detectChanges();
  }

  /** Enables and clicks the button while it still reads "Submit", leaving the step evaluated. */
  function submitCurrentQuestion(): void {
    enableSubmit();
    queryButton().click();
    fixture.detectChanges();
  }

  function queryChild(): SinglepickComponent {
    return fixture.debugElement.query(By.directive(SinglepickComponent)).componentInstance as SinglepickComponent;
  }

  function queryButton(): HTMLButtonElement {
    return fixture.debugElement.query(By.css('button')).nativeElement as HTMLButtonElement;
  }
});

function answerWithCorrectOption(correctOptionId: number): Answer {
  return new Answer(1, ATTEMPT_ID, QUESTION_ID, SUBMITTED_OPTION_ID, correctOptionId, NOW);
}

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
