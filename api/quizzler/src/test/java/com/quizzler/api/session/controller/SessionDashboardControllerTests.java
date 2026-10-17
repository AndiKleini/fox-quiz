package com.quizzler.api.session.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.quizzler.api.questions.domain.DecisionQuestion;
import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.dto.DashboardOptionDto;
import com.quizzler.api.session.dto.DashboardQuestionDto;
import com.quizzler.api.session.dto.DashboardQuestionPageDto;
import com.quizzler.api.session.dto.SessionDashboardDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSpecificationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class SessionDashboardControllerTests {

    private static final String DASHBOARD_URI = "/session/{publicId}/dashboard";
    private static final String QUESTIONS_URI = "/session/{publicId}/dashboard/questions";
    private static final String SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final Instant SUBMITTED_AT = Instant.parse("2026-08-22T09:00:00Z");

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuizSpecificationRepository quizSpecificationRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    private QuizSession session;
    private Long singlePickQuestionId;
    private Long singlePickCorrectOptionId;
    private Long singlePickWrongOptionId;
    private Long decisionQuestionId;

    @BeforeEach
    void seedTestData() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        quizSpecificationRepository.deleteAll();
        questionRepository.deleteAll();

        SinglePickQuestion singlePick = new SinglePickQuestion("Single pick title", "Single pick text");
        singlePick.addOption(new QuestionOption("Correct option", OptionState.CORRECT));
        singlePick.addOption(new QuestionOption("Wrong option", OptionState.INCORRECT));
        SinglePickQuestion savedSinglePick = questionRepository.save(singlePick);
        singlePickQuestionId = savedSinglePick.getId();
        singlePickCorrectOptionId = savedSinglePick.getCorrectOptionIds().get(0);
        singlePickWrongOptionId = savedSinglePick.getOptions().stream()
                .filter(option -> !option.isCorrect())
                .findFirst().orElseThrow().getId();

        DecisionQuestion decision =
                new DecisionQuestion("Decision title", "Decision text", "is affected", "is not affected");
        decision.addOption(new QuestionOption("Affected option", OptionState.CORRECT));
        decision.addOption(new QuestionOption("Unaffected option", OptionState.INCORRECT));
        decisionQuestionId = questionRepository.save(decision).getId();

        QuizSpecification specification = quizSpecificationRepository.save(
                new QuizSpecification(List.of(singlePickQuestionId, decisionQuestionId)));
        session = quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, specification));
    }

    @Test
    public void getDashboard_returns_started_and_finished_attempts(@Autowired WebTestClient webTestClient) {
        QuizAttempt finished = quizAttemptRepository.save(new QuizAttempt("attempt-finished", session));
        answerRepository.save(answer(finished, singlePickQuestionId, SUBMITTED_AT, singlePickCorrectOptionId));
        answerRepository.save(answer(finished, decisionQuestionId, SUBMITTED_AT, List.of()));
        QuizAttempt running = quizAttemptRepository.save(new QuizAttempt("attempt-running", session));
        answerRepository.save(answer(running, singlePickQuestionId, SUBMITTED_AT, singlePickWrongOptionId));

        webTestClient.get().uri(DASHBOARD_URI, SESSION_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(SessionDashboardDto.class)
                .value(dto -> assertThat(dto).usingRecursiveComparison()
                        .isEqualTo(new SessionDashboardDto(SESSION_PUBLIC_ID, 2L, 1L, 2)));
    }

    @Test
    public void getDashboard_for_a_session_without_any_attempt_returns_zero_figures(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(DASHBOARD_URI, SESSION_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(SessionDashboardDto.class)
                .value(dto -> assertThat(dto).usingRecursiveComparison()
                        .isEqualTo(new SessionDashboardDto(SESSION_PUBLIC_ID, 0L, 0L, 2)));
    }

    @Test
    public void getDashboard_when_sesssaveion_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(DASHBOARD_URI, "unknown-session").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void getDashboard_of_an_unknown_session_does_not_echo_the_public_id_in_the_response(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(DASHBOARD_URI, "unknown-session").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class).isEqualTo("Session not found");
    }

    @Test
    public void getQuestions_returns_the_figures_of_the_questions_of_the_specification(@Autowired WebTestClient webTestClient) {
        QuizAttempt first = quizAttemptRepository.save(new QuizAttempt("attempt-1", session));
        QuizAttempt second = quizAttemptRepository.save(new QuizAttempt("attempt-2", session));
        answerRepository.save(answer(first, singlePickQuestionId, SUBMITTED_AT, singlePickCorrectOptionId));
        answerRepository.save(answer(second, singlePickQuestionId, SUBMITTED_AT, singlePickWrongOptionId));

        webTestClient.get().uri(QUESTIONS_URI, SESSION_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(DashboardQuestionPageDto.class)
                .value(page -> {
                    assertThat(page.getPage()).isZero();
                    assertThat(page.getSize()).isEqualTo(20);
                    assertThat(page.getTotalElements()).isEqualTo(2);
                    assertThat(page.isLast()).isTrue();
                    assertThat(page.getContent())
                            .extracting(DashboardQuestionDto::getQuestionId,
                                    DashboardQuestionDto::getPosition,
                                    DashboardQuestionDto::getTitle,
                                    DashboardQuestionDto::getText,
                                    DashboardQuestionDto::getType,
                                    DashboardQuestionDto::getAnswerCount,
                                    DashboardQuestionDto::getCorrectCount,
                                    DashboardQuestionDto::getIncorrectCount)
                            .containsExactly(
                                    tuple(singlePickQuestionId, 0, "Single pick title", "Single pick text",
                                            QuestionKind.SINGLE_PICK, 2, 1, 1),
                                    tuple(decisionQuestionId, 1, "Decision title", "Decision text",
                                            QuestionKind.DECISION, 0, 0, 0));

                    DashboardQuestionDto singlePick = page.getContent().get(0);
                    assertThat(singlePick.getOptions())
                            .extracting(DashboardOptionDto::getOptionId,
                                    DashboardOptionDto::getText,
                                    DashboardOptionDto::isCorrect,
                                    DashboardOptionDto::getPickedCount)
                            .containsExactly(
                                    tuple(singlePickCorrectOptionId, "Correct option", true, 1),
                                    tuple(singlePickWrongOptionId, "Wrong option", false, 1));

                    DashboardQuestionDto decision = page.getContent().get(1);
                    assertThat(decision.getPositiveCategory()).isEqualTo("is affected");
                    assertThat(decision.getNegativeCategory()).isEqualTo("is not affected");
                    assertThat(singlePick.getPositiveCategory()).isNull();
                });
    }

    @Test
    public void getQuestions_serves_the_list_slice_by_slice_in_a_stable_order(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(builder -> builder.path(QUESTIONS_URI)
                        .queryParam("page", 0).queryParam("size", 1).build(SESSION_PUBLIC_ID))
                .exchange()
                .expectStatus().isOk()
                .expectBody(DashboardQuestionPageDto.class)
                .value(page -> {
                    assertThat(page.isLast()).isFalse();
                    assertThat(page.getContent())
                            .extracting(DashboardQuestionDto::getQuestionId, DashboardQuestionDto::getPosition)
                            .containsExactly(tuple(singlePickQuestionId, 0));
                });

        webTestClient.get().uri(builder -> builder.path(QUESTIONS_URI)
                        .queryParam("page", 1).queryParam("size", 1).build(SESSION_PUBLIC_ID))
                .exchange()
                .expectStatus().isOk()
                .expectBody(DashboardQuestionPageDto.class)
                .value(page -> {
                    assertThat(page.isLast()).isTrue();
                    assertThat(page.getContent())
                            .extracting(DashboardQuestionDto::getQuestionId, DashboardQuestionDto::getPosition)
                            .containsExactly(tuple(decisionQuestionId, 1));
                });
    }

    @Test
    public void getQuestions_counts_the_most_recent_answer_of_an_attempt_only(@Autowired WebTestClient webTestClient) {
        QuizAttempt attempt = quizAttemptRepository.save(new QuizAttempt("attempt-1", session));
        answerRepository.save(answer(attempt, singlePickQuestionId, SUBMITTED_AT, singlePickWrongOptionId));
        answerRepository.save(answer(attempt, singlePickQuestionId,
                SUBMITTED_AT.plus(1, ChronoUnit.MINUTES), singlePickCorrectOptionId));

        webTestClient.get().uri(QUESTIONS_URI, SESSION_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(DashboardQuestionPageDto.class)
                .value(page -> {
                    DashboardQuestionDto singlePick = page.getContent().get(0);
                    assertThat(singlePick.getAnswerCount()).isEqualTo(1);
                    assertThat(singlePick.getCorrectCount()).isEqualTo(1);
                    assertThat(singlePick.getOptions())
                            .extracting(DashboardOptionDto::getPickedCount)
                            .containsExactly(1, 0);
                });
    }

    @Test
    public void getQuestions_when_page_is_negative_returns_400(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(builder -> builder.path(QUESTIONS_URI)
                        .queryParam("page", -1).build(SESSION_PUBLIC_ID))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void getQuestions_when_size_is_below_one_returns_400(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(builder -> builder.path(QUESTIONS_URI)
                        .queryParam("size", 0).build(SESSION_PUBLIC_ID))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void getQuestions_when_session_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(QUESTIONS_URI, "unknown-session").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void getQuestions_of_an_unknown_session_does_not_echo_the_public_id_in_the_response(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(QUESTIONS_URI, "unknown-session").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class).isEqualTo("Session not found");
    }

    @Test
    public void dashboard_calls_do_not_change_any_session_attempt_or_answer(@Autowired WebTestClient webTestClient) {
        QuizAttempt attempt = quizAttemptRepository.save(new QuizAttempt("attempt-1", session));
        answerRepository.save(answer(attempt, singlePickQuestionId, SUBMITTED_AT, singlePickCorrectOptionId));

        for (int call = 0; call < 2; call++) {
            webTestClient.get().uri(DASHBOARD_URI, SESSION_PUBLIC_ID).exchange().expectStatus().isOk();
            webTestClient.get().uri(QUESTIONS_URI, SESSION_PUBLIC_ID).exchange().expectStatus().isOk();
        }

        assertThat(quizSessionRepository.count()).isEqualTo(1);
        assertThat(quizAttemptRepository.count()).isEqualTo(1);
        assertThat(answerRepository.findAll())
                .extracting(Answer::getQuestionId, Answer::getSubmittedAt)
                .containsExactly(tuple(singlePickQuestionId, SUBMITTED_AT));
    }

    private static Answer answer(QuizAttempt attempt, long questionId, Instant submittedAt, Long selectedOptionId) {
        return answer(attempt, questionId, submittedAt, List.of(selectedOptionId));
    }

    private static Answer answer(QuizAttempt attempt, long questionId, Instant submittedAt, List<Long> selectedOptionIds) {
        return new Answer(attempt, questionId, selectedOptionIds, submittedAt);
    }
}
