package com.quizzler.api.session.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.InstanceOfAssertFactories;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.quizzler.api.questions.domain.MultiPickQuestion;
import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.dto.AnswerDto;
import com.quizzler.api.session.dto.AnswerSubmissionDto;
import com.quizzler.api.session.dto.QuestionDescriptorDto;
import com.quizzler.api.session.dto.QuizAttemptDto;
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
public class QuizAttemptControllerTests {

    private static final int NON_EXISTING_QUESTION_ID = 1000;
    private static final String ATTEMPT_URI = "/session/{publicId}/attempt";
    private static final String ATTEMPT_BY_ID_URI = "/session/{publicId}/attempt/{attemptPublicId}";
    private static final String ANSWER_URI = "/session/{publicId}/attempt/{attemptPublicId}/answer";
    private static final String SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final String OTHER_SESSION_PUBLIC_ID = "99999999-8888-7777-6666-555555555555";
    private static final String ATTEMPT_PUBLIC_ID = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    private static final long SELECTED_OPTION_ID = 3L;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizSpecificationRepository quizSpecificationRepository;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private AnswerRepository answerRepository;

    private Long seededQuestionId;
    private Long seededCorrectOptionId;
    private QuizSpecification seededSpecification;

    @BeforeEach
    void seedTestData() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        quizSpecificationRepository.deleteAll();
        questionRepository.deleteAll();

        SinglePickQuestion question = new SinglePickQuestion("Title", "Text");
        question.addOption(new QuestionOption("Wrong option", OptionState.INCORRECT));
        question.addOption(new QuestionOption("Correct option", OptionState.CORRECT));
        SinglePickQuestion savedQuestion = questionRepository.save(question);
        seededQuestionId = savedQuestion.getId();
        seededCorrectOptionId = savedQuestion.getCorrectOptionIds().get(0);
        seededSpecification = quizSpecificationRepository.save(
                new QuizSpecification(List.of(seededQuestionId)));
    }

    @Test
    public void createAttempt_returns_attempt_with_the_question_sequence_of_the_specification(@Autowired WebTestClient webTestClient) {
        quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, seededSpecification));

        webTestClient.post().uri(ATTEMPT_URI, SESSION_PUBLIC_ID)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(QuizAttemptDto.class)
                .value(dto -> {
                    assertThat(dto.getAttemptId()).isNotBlank();
                    assertThat(dto.getSessionId()).isEqualTo(SESSION_PUBLIC_ID);
                    assertThat(dto.getQuestions())
                            .extracting(QuestionDescriptorDto::getId, QuestionDescriptorDto::getType)
                            .containsExactly(tuple(seededQuestionId, QuestionKind.SINGLE_PICK));
                    assertThat(dto.isCompleted()).isFalse();
                });
    }

    @Test
    public void createAttempt_when_session_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        webTestClient.post().uri(ATTEMPT_URI, SESSION_PUBLIC_ID)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class)
                .isEqualTo("Session " + SESSION_PUBLIC_ID + " not found");
    }

    @Test
    public void createAttempt_when_specification_has_no_questions_returns_409(@Autowired WebTestClient webTestClient) {
        QuizSpecification emptySpecification = quizSpecificationRepository.save(new QuizSpecification(List.of()));
        quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, emptySpecification));

        webTestClient.post().uri(ATTEMPT_URI, SESSION_PUBLIC_ID)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody(String.class)
                .isEqualTo("Quiz specification for session " + SESSION_PUBLIC_ID + " has no questions");
    }

    @Test
    public void getAttempt_returns_the_question_sequence_in_specification_order(@Autowired WebTestClient webTestClient) {
        SinglePickQuestion second = new SinglePickQuestion("Title 2", "Text 2");
        second.addOption(new QuestionOption("Correct option", OptionState.CORRECT));
        Long secondQuestionId = questionRepository.save(second).getId();
        QuizSpecification multiSpec = quizSpecificationRepository.save(
                new QuizSpecification(List.of(seededQuestionId, secondQuestionId)));
        QuizSession session = quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, multiSpec));
        QuizAttempt attempt = quizAttemptRepository.save(
                new QuizAttempt(ATTEMPT_PUBLIC_ID, session));
        answerRepository.save(new Answer(attempt, seededQuestionId, List.of(SELECTED_OPTION_ID), Instant.now()));

        webTestClient.get().uri(ATTEMPT_BY_ID_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(QuizAttemptDto.class)
                .value(dto -> {
                    assertThat(dto.getAttemptId()).isEqualTo(ATTEMPT_PUBLIC_ID);
                    assertThat(dto.getSessionId()).isEqualTo(SESSION_PUBLIC_ID);
                    assertThat(dto.getQuestions())
                            .extracting(QuestionDescriptorDto::getId, QuestionDescriptorDto::getType)
                            .containsExactly(
                                    tuple(seededQuestionId, QuestionKind.SINGLE_PICK),
                                    tuple(secondQuestionId, QuestionKind.SINGLE_PICK));
                    assertThat(dto.isCompleted()).isFalse();
                });
    }

    @Test
    public void getAttempt_when_all_questions_answered_returns_completed(@Autowired WebTestClient webTestClient) {
        QuizSession session = quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, seededSpecification));
        QuizAttempt attempt = quizAttemptRepository.save(
                new QuizAttempt(ATTEMPT_PUBLIC_ID, session));
        answerRepository.save(new Answer(attempt, seededQuestionId, List.of(SELECTED_OPTION_ID), Instant.now()));

        webTestClient.get().uri(ATTEMPT_BY_ID_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(QuizAttemptDto.class)
                .value(dto -> assertThat(dto.isCompleted()).isTrue());
    }

    @Test
    public void getAttempt_when_attempt_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, seededSpecification));

        webTestClient.get().uri(ATTEMPT_BY_ID_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID).exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class)
                .isEqualTo("Attempt " + ATTEMPT_PUBLIC_ID + " not found");
    }

    @Test
    public void getAttempt_when_attempt_belongs_to_another_session_returns_404(@Autowired WebTestClient webTestClient) {
        quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, seededSpecification));
        QuizSession otherSession = quizSessionRepository.save(new QuizSession(OTHER_SESSION_PUBLIC_ID, seededSpecification));
        quizAttemptRepository.save(new QuizAttempt(ATTEMPT_PUBLIC_ID, otherSession));

        webTestClient.get().uri(ATTEMPT_BY_ID_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID).exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class)
                .isEqualTo("Attempt " + ATTEMPT_PUBLIC_ID + " does not belong to session " + SESSION_PUBLIC_ID);
    }

    @Test
    public void submitAnswer_inserts_new_answer_for_attempt(@Autowired WebTestClient webTestClient) {
        QuizSession session = quizSessionRepository.save(
                new QuizSession(SESSION_PUBLIC_ID, seededSpecification));
        quizAttemptRepository.save(new QuizAttempt(ATTEMPT_PUBLIC_ID, session));
        AnswerSubmissionDto submission = new AnswerSubmissionDto(seededQuestionId, List.of(SELECTED_OPTION_ID));
        Instant before = Instant.now().minus(1, ChronoUnit.SECONDS);

        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(submission)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(AnswerDto.class)
                .value(dto -> {
                    AnswerDto expected = new AnswerDto(
                            dto.getId(), ATTEMPT_PUBLIC_ID, seededQuestionId, List.of(SELECTED_OPTION_ID),
                            List.of(seededCorrectOptionId), dto.getSubmittedAt());
                    assertThat(dto.getId()).isNotNull();
                    assertThat(dto).usingRecursiveComparison().isEqualTo(expected);
                    assertThat(dto.getSubmittedAt()).isAfterOrEqualTo(before);
                });
    }

    @Test
    public void submitAnswer_when_called_twice_inserts_two_answers(@Autowired WebTestClient webTestClient) {
        QuizSession session = quizSessionRepository.save(
                new QuizSession(SESSION_PUBLIC_ID, seededSpecification));
        quizAttemptRepository.save(new QuizAttempt(ATTEMPT_PUBLIC_ID, session));
        AnswerSubmissionDto first = new AnswerSubmissionDto(seededQuestionId, List.of(1L));
        AnswerSubmissionDto second = new AnswerSubmissionDto(seededQuestionId, List.of(2L));

        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(first).exchange().expectStatus().isCreated();
        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(second).exchange().expectStatus().isCreated();

        List<Answer> stored = answerRepository.findAll();
        assertThat(stored).hasSize(2);
        assertThat(stored).flatExtracting(Answer::getSelectedOptionIds).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    public void submitAnswer_for_a_multi_pick_question_stores_every_selected_option_and_returns_all_correct_ones(
            @Autowired WebTestClient webTestClient) {
        MultiPickQuestion question = new MultiPickQuestion("Multi title", "Multi text");
        question.addOption(new QuestionOption("First correct", OptionState.CORRECT));
        question.addOption(new QuestionOption("Wrong", OptionState.INCORRECT));
        question.addOption(new QuestionOption("Second correct", OptionState.CORRECT));
        MultiPickQuestion savedQuestion = questionRepository.save(question);
        List<Long> correctOptionIds = savedQuestion.getCorrectOptionIds();
        List<Long> selectedOptionIds = List.of(correctOptionIds.get(0), savedQuestion.getOptions().get(1).getId());
        QuizSpecification specification = quizSpecificationRepository.save(
                new QuizSpecification(List.of(savedQuestion.getId())));
        QuizSession session = quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, specification));
        quizAttemptRepository.save(new QuizAttempt(ATTEMPT_PUBLIC_ID, session));

        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(new AnswerSubmissionDto(savedQuestion.getId(), selectedOptionIds))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(AnswerDto.class)
                .value(dto -> {
                    assertThat(dto.getSelectedOptionIds()).containsExactlyInAnyOrderElementsOf(selectedOptionIds);
                    assertThat(dto.getCorrectOptionIds()).containsExactlyInAnyOrderElementsOf(correctOptionIds);
                    assertThat(dto.getCorrectOptionIds()).hasSize(2);
                });

        assertThat(answerRepository.findAll())
                .singleElement()
                .extracting(Answer::getSelectedOptionIds, InstanceOfAssertFactories.collection(Long.class))
                .containsExactlyInAnyOrderElementsOf(selectedOptionIds);
    }

    @Test
    public void submitAnswer_when_attempt_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(new AnswerSubmissionDto(seededQuestionId, List.of(SELECTED_OPTION_ID)))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void submitAnswer_when_question_not_exists_in_question_context_returns_500(@Autowired WebTestClient webTestClient) {
        QuizSession session = quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, seededSpecification));
        // When upgrading to Java 21 apply a _ = pattern to the result of save() to avoid the warning about unused return value.
        quizAttemptRepository.save(new QuizAttempt(ATTEMPT_PUBLIC_ID, session));

        webTestClient.post().uri(ANSWER_URI, SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID)
                .bodyValue(new AnswerSubmissionDto(NON_EXISTING_QUESTION_ID, List.of(SELECTED_OPTION_ID)))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
