package com.quizzler.api.session.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.SessionOption;
import com.quizzler.api.session.domain.question.SessionQuestion;
import com.quizzler.api.session.dto.DashboardOptionDto;
import com.quizzler.api.session.dto.DashboardQuestionDto;
import com.quizzler.api.session.dto.DashboardQuestionPageDto;
import com.quizzler.api.session.dto.SessionDashboardDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.AnswerRepository.AnsweredQuestion;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SessionDashboardServiceTests {

    private static final String SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final long FIRST_QUESTION_ID = 42L;
    private static final long SECOND_QUESTION_ID = 43L;
    private static final long THIRD_QUESTION_ID = 44L;
    private static final Instant SUBMITTED_AT = Instant.parse("2026-08-22T09:00:00Z");
    private static final boolean IN_SOLUTION = true;
    private static final boolean NOT_IN_SOLUTION = false;

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @Mock
    private QuizAttemptRepository quizAttemptRepository;

    @Mock
    private AnswerRepository answerRepository;

    @Mock
    private QuestionLookup questionLookup;

    @InjectMocks
    private SessionDashboardService sessionDashboardService;

    @Test
    void getDashboard_counts_every_attempt_as_started_and_the_complete_ones_as_finished() {
        QuizSession session = session(FIRST_QUESTION_ID, SECOND_QUESTION_ID);
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));
        Mockito.when(quizAttemptRepository.countBySession(session)).thenReturn(3L);
        Mockito.when(answerRepository.findAnsweredQuestionsBySession(session)).thenReturn(List.of(
                answered(1L, FIRST_QUESTION_ID),
                answered(1L, SECOND_QUESTION_ID),
                answered(2L, FIRST_QUESTION_ID)));

        SessionDashboardDto dto = sessionDashboardService.getDashboard(SESSION_PUBLIC_ID);

        assertThat(dto).usingRecursiveComparison()
                .isEqualTo(new SessionDashboardDto(SESSION_PUBLIC_ID, 3L, 1L, 2));
    }

    @Test
    void getDashboard_for_a_session_without_any_attempt_reports_zero_figures() {
        QuizSession session = session(FIRST_QUESTION_ID);
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));
        Mockito.when(quizAttemptRepository.countBySession(session)).thenReturn(0L);
        Mockito.when(answerRepository.findAnsweredQuestionsBySession(session)).thenReturn(List.of());

        SessionDashboardDto dto = sessionDashboardService.getDashboard(SESSION_PUBLIC_ID);

        assertThat(dto).usingRecursiveComparison()
                .isEqualTo(new SessionDashboardDto(SESSION_PUBLIC_ID, 0L, 0L, 1));
    }

    @Test
    void getDashboard_when_specification_has_no_questions_reports_no_finished_attempt() {
        QuizSession session = session();
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));
        Mockito.when(quizAttemptRepository.countBySession(session)).thenReturn(2L);

        SessionDashboardDto dto = sessionDashboardService.getDashboard(SESSION_PUBLIC_ID);

        assertThat(dto.getStartedAttempts()).isEqualTo(2L);
        assertThat(dto.getFinishedAttempts()).isZero();
    }

    @Test
    void getDashboard_when_session_not_found_throws_404() {
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionDashboardService.getDashboard(SESSION_PUBLIC_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getQuestions_identifies_a_question_by_id_title_and_text() {
        QuizSession session = session(FIRST_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), singlePickQuestion(FIRST_QUESTION_ID));
        expectNoAnswers(session, List.of(FIRST_QUESTION_ID));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        // the trainer names a question by its id and reads its wording once the entry is expanded
        assertThat(statistics.getQuestionId()).isEqualTo(FIRST_QUESTION_ID);
        assertThat(statistics.getTitle()).isEqualTo("Question " + FIRST_QUESTION_ID);
        assertThat(statistics.getText()).isEqualTo("Text of question " + FIRST_QUESTION_ID);
    }

    @Test
    void getQuestions_returns_the_slice_in_specification_order_with_its_positions() {
        QuizSession session = session(THIRD_QUESTION_ID, FIRST_QUESTION_ID, SECOND_QUESTION_ID);
        expectSession(session);
        // a lookup result carries no order - the service has to arrange it along the specification
        expectQuestions(List.of(THIRD_QUESTION_ID, FIRST_QUESTION_ID),
                singlePickQuestion(FIRST_QUESTION_ID), singlePickQuestion(THIRD_QUESTION_ID));
        expectNoAnswers(session, List.of(THIRD_QUESTION_ID, FIRST_QUESTION_ID));

        DashboardQuestionPageDto page = sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 2);

        assertThat(page.getPage()).isZero();
        assertThat(page.getSize()).isEqualTo(2);
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.isLast()).isFalse();
        assertThat(page.getContent())
                .extracting(DashboardQuestionDto::getQuestionId, DashboardQuestionDto::getPosition)
                .containsExactly(tuple(THIRD_QUESTION_ID, 0), tuple(FIRST_QUESTION_ID, 1));
    }

    @Test
    void getQuestions_marks_the_slice_that_ends_the_list_as_last() {
        QuizSession session = session(FIRST_QUESTION_ID, SECOND_QUESTION_ID, THIRD_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(THIRD_QUESTION_ID), singlePickQuestion(THIRD_QUESTION_ID));
        expectNoAnswers(session, List.of(THIRD_QUESTION_ID));

        DashboardQuestionPageDto page = sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 1, 2);

        assertThat(page.isLast()).isTrue();
        assertThat(page.getContent())
                .extracting(DashboardQuestionDto::getQuestionId, DashboardQuestionDto::getPosition)
                .containsExactly(tuple(THIRD_QUESTION_ID, 2));
    }

    @Test
    void getQuestions_beyond_the_end_of_the_list_returns_an_empty_last_slice() {
        expectSession(session(FIRST_QUESTION_ID));

        DashboardQuestionPageDto page = sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 7, 20);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.isLast()).isTrue();
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getQuestions_counts_an_answer_as_correct_only_when_it_matches_the_solution_completely() {
        QuizSession session = session(FIRST_QUESTION_ID);
        SessionQuestion question = multiPickQuestion(FIRST_QUESTION_ID,
                option(1L, IN_SOLUTION),
                option(2L, IN_SOLUTION),
                option(3L, NOT_IN_SOLUTION));
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), question);
        expectAnswers(session, List.of(FIRST_QUESTION_ID),
                answer(1L, attempt(1L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 2L, 1L),
                answer(2L, attempt(2L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L),
                answer(3L, attempt(3L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L, 2L, 3L));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getAnswerCount()).isEqualTo(3);
        // the selection order does not matter, a partially correct answer counts as incorrect
        assertThat(statistics.getCorrectCount()).isEqualTo(1);
        assertThat(statistics.getIncorrectCount()).isEqualTo(2);
    }

    @Test
    void getQuestions_counts_only_the_most_recent_answer_of_an_attempt() {
        QuizSession session = session(FIRST_QUESTION_ID);
        QuizAttempt attempt = attempt(1L, session);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID),
                singlePickQuestion(FIRST_QUESTION_ID, option(1L, IN_SOLUTION), option(2L, NOT_IN_SOLUTION)));
        expectAnswers(session, List.of(FIRST_QUESTION_ID),
                answer(1L, attempt, FIRST_QUESTION_ID, SUBMITTED_AT, 2L),
                answer(2L, attempt, FIRST_QUESTION_ID, SUBMITTED_AT.plus(1, ChronoUnit.MINUTES), 1L));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getAnswerCount()).isEqualTo(1);
        assertThat(statistics.getCorrectCount()).isEqualTo(1);
        assertThat(statistics.getOptions())
                .extracting(DashboardOptionDto::getOptionId, DashboardOptionDto::getPickedCount)
                .containsExactly(tuple(1L, 1), tuple(2L, 0));
    }

    @Test
    void getQuestions_counts_how_often_every_option_was_picked() {
        QuizSession session = session(FIRST_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), singlePickQuestion(FIRST_QUESTION_ID,
                option(1L, IN_SOLUTION),
                option(2L, NOT_IN_SOLUTION),
                option(3L, NOT_IN_SOLUTION)));
        expectAnswers(session, List.of(FIRST_QUESTION_ID),
                answer(1L, attempt(1L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 2L),
                answer(2L, attempt(2L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 2L),
                answer(3L, attempt(3L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        // the distractor that lures the quizzers has to be visible as such
        assertThat(statistics.getOptions())
                .extracting(DashboardOptionDto::getOptionId, DashboardOptionDto::isCorrect, DashboardOptionDto::getPickedCount)
                .containsExactly(
                        tuple(1L, true, 1),
                        tuple(2L, false, 2),
                        tuple(3L, false, 0));
    }

    @Test
    void getQuestions_reports_zero_figures_for_a_question_no_attempt_has_reached() {
        QuizSession session = session(FIRST_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID),
                singlePickQuestion(FIRST_QUESTION_ID, option(1L, IN_SOLUTION), option(2L, NOT_IN_SOLUTION)));
        expectNoAnswers(session, List.of(FIRST_QUESTION_ID));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getAnswerCount()).isZero();
        assertThat(statistics.getCorrectCount()).isZero();
        assertThat(statistics.getIncorrectCount()).isZero();
        assertThat(statistics.getOptions())
                .extracting(DashboardOptionDto::getPickedCount)
                .containsExactly(0, 0);
    }

    @Test
    void getQuestions_labels_a_decision_question_with_its_own_categories() {
        QuizSession session = session(FIRST_QUESTION_ID);
        SessionQuestion question = decisionQuestion(FIRST_QUESTION_ID, "is affected", "is not affected",
                option(1L, IN_SOLUTION), option(2L, NOT_IN_SOLUTION));
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), question);
        expectAnswers(session, List.of(FIRST_QUESTION_ID),
                answer(1L, attempt(1L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getType()).isEqualTo(QuestionKind.DECISION);
        assertThat(statistics.getPositiveCategory()).isEqualTo("is affected");
        assertThat(statistics.getNegativeCategory()).isEqualTo("is not affected");
        // picked means mapped to the first category, which is what the submitted selection carries
        assertThat(statistics.getOptions())
                .extracting(DashboardOptionDto::getOptionId, DashboardOptionDto::getPickedCount)
                .containsExactly(tuple(1L, 1), tuple(2L, 0));
    }

    @Test
    void getQuestions_counts_a_decision_answer_as_correct_only_when_every_option_sits_in_the_right_category() {
        QuizSession session = session(FIRST_QUESTION_ID);
        SessionQuestion question = decisionQuestion(FIRST_QUESTION_ID, "is affected", "is not affected",
                option(1L, IN_SOLUTION),
                option(2L, NOT_IN_SOLUTION),
                option(3L, IN_SOLUTION));
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), question);
        expectAnswers(session, List.of(FIRST_QUESTION_ID),
                // the whole mapping is right - only the first category travels over the wire
                answer(1L, attempt(1L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L, 3L),
                // one option in the wrong category is enough to make the answer incorrect
                answer(2L, attempt(2L, session), FIRST_QUESTION_ID, SUBMITTED_AT, 1L, 2L, 3L),
                // everything mapped to the second category, which is not the solution here
                answer(3L, attempt(3L, session), FIRST_QUESTION_ID, SUBMITTED_AT));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getAnswerCount()).isEqualTo(3);
        assertThat(statistics.getCorrectCount()).isEqualTo(1);
        assertThat(statistics.getIncorrectCount()).isEqualTo(2);
        // picked counts the mappings to the first category, the second one is the complement
        assertThat(statistics.getOptions())
                .extracting(DashboardOptionDto::getOptionId, DashboardOptionDto::getPickedCount)
                .containsExactly(tuple(1L, 2), tuple(2L, 1), tuple(3L, 2));
    }

    @Test
    void getQuestions_leaves_the_category_labels_empty_for_the_other_question_types() {
        QuizSession session = session(FIRST_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), singlePickQuestion(FIRST_QUESTION_ID, option(1L, IN_SOLUTION)));
        expectNoAnswers(session, List.of(FIRST_QUESTION_ID));

        DashboardQuestionDto statistics = onlyQuestionOf(sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20));

        assertThat(statistics.getPositiveCategory()).isNull();
        assertThat(statistics.getNegativeCategory()).isNull();
    }

    @Test
    void getQuestions_caps_the_slice_size_and_reports_the_effective_one() {
        QuizSession session = session(FIRST_QUESTION_ID);
        expectSession(session);
        expectQuestions(List.of(FIRST_QUESTION_ID), singlePickQuestion(FIRST_QUESTION_ID));
        expectNoAnswers(session, List.of(FIRST_QUESTION_ID));

        DashboardQuestionPageDto page = sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 5000);

        assertThat(page.getSize()).isEqualTo(SessionDashboardService.MAX_PAGE_SIZE);
    }

    @Test
    void getQuestions_rejects_a_negative_page() {
        assertThatThrownBy(() -> sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, -1, 20))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getQuestions_rejects_a_slice_size_below_one() {
        assertThatThrownBy(() -> sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 0))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getQuestions_when_session_not_found_throws_404() {
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionDashboardService.getQuestions(SESSION_PUBLIC_ID, 0, 20))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private void expectSession(QuizSession session) {
        Mockito.when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));
    }

    private void expectQuestions(List<Long> requestedIds, SessionQuestion... questions) {
        Mockito.when(questionLookup.findQuestions(requestedIds)).thenReturn(
                Arrays.stream(questions).collect(Collectors.toMap(SessionQuestion::questionId, Function.identity())));
    }

    private void expectAnswers(QuizSession session, List<Long> questionIds, Answer... answers) {
        Mockito.when(answerRepository.findByAttemptSessionAndQuestionIdIn(session, questionIds))
                .thenReturn(List.of(answers));
    }

    private void expectNoAnswers(QuizSession session, List<Long> questionIds) {
        expectAnswers(session, questionIds);
    }

    private static DashboardQuestionDto onlyQuestionOf(DashboardQuestionPageDto page) {
        assertThat(page.getContent()).hasSize(1);
        return page.getContent().get(0);
    }

    private static QuizSession session(long... questionIds) {
        List<Long> specificationQuestionIds = Arrays.stream(questionIds).boxed().collect(Collectors.toList());
        return new QuizSession(SESSION_PUBLIC_ID, new QuizSpecification(specificationQuestionIds));
    }

    private static QuizAttempt attempt(long id, QuizSession session) {
        QuizAttempt attempt = new QuizAttempt("attempt-" + id, session);
        ReflectionTestUtils.setField(attempt, "id", id);
        return attempt;
    }

    private static Answer answer(long id, QuizAttempt attempt, long questionId, Instant submittedAt, Long... selectedOptionIds) {
        Answer answer = new Answer(attempt, questionId, List.of(selectedOptionIds), submittedAt);
        ReflectionTestUtils.setField(answer, "id", id);
        return answer;
    }

    private static SessionOption option(long id, boolean inSolution) {
        return new SessionOption(id, "Option " + id, inSolution);
    }

    private static SessionQuestion singlePickQuestion(long id, SessionOption... options) {
        return question(id, QuestionKind.SINGLE_PICK, null, null, options);
    }

    private static SessionQuestion multiPickQuestion(long id, SessionOption... options) {
        return question(id, QuestionKind.MULTI_PICK, null, null, options);
    }

    private static SessionQuestion decisionQuestion(long id, String positive, String negative, SessionOption... options) {
        return question(id, QuestionKind.DECISION, positive, negative, options);
    }

    private static SessionQuestion question(long id, QuestionKind kind, String positive, String negative,
                                            SessionOption... options) {
        return new SessionQuestion(
                id, kind, "Question " + id, "Text of question " + id, positive, negative, List.of(options));
    }

    private static AnsweredQuestion answered(long attemptId, long questionId) {
        return new AnsweredQuestion() {

            @Override
            public Long getAttemptId() {
                return attemptId;
            }

            @Override
            public Long getQuestionId() {
                return questionId;
            }
        };
    }
}
