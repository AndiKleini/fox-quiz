package com.quizzler.api.session.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.dto.QuestionDescriptorDto;
import com.quizzler.api.session.dto.QuizAttemptDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class QuizAttemptServiceTests {

    private static final String SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final String ATTEMPT_PUBLIC_ID = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    private static final long FIRST_QUESTION_ID = 42L;
    private static final long SECOND_QUESTION_ID = 43L;
    private static final long THIRD_QUESTION_ID = 44L;

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @Mock
    private QuizAttemptRepository quizAttemptRepository;

    @Mock
    private AnswerRepository answerRepository;

    @Mock
    private QuestionLookup questionLookup;

    @InjectMocks
    private QuizAttemptService quizAttemptService;

    @Test
    void createAttempt_persists_new_attempt_with_first_question_of_specification() {
        QuizSpecification specification = new QuizSpecification(List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID));
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));
        when(quizAttemptRepository.save(any(QuizAttempt.class))).thenAnswer(call -> call.getArgument(0));
        when(questionLookup.findKinds(List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID)))
                .thenReturn(singlePickQuestions(FIRST_QUESTION_ID, SECOND_QUESTION_ID));

        QuizAttemptDto dto = quizAttemptService.createAttempt(SESSION_PUBLIC_ID);

        QuizAttemptDto expected = new QuizAttemptDto(null, SESSION_PUBLIC_ID, false,
                List.of(descriptor(FIRST_QUESTION_ID), descriptor(SECOND_QUESTION_ID)));
        assertThat(dto)
                .usingRecursiveComparison()
                .ignoringFields("attemptId")
                .isEqualTo(expected);
        assertThat(dto.getAttemptId()).isNotBlank();

        ArgumentCaptor<QuizAttempt> saved = ArgumentCaptor.forClass(QuizAttempt.class);
        verify(quizAttemptRepository).save(saved.capture());
        assertThat(saved.getValue().getSession()).isSameAs(session);
    }

    @Test
    void createAttempt_when_session_not_found_throws() {
        when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> quizAttemptService.createAttempt(SESSION_PUBLIC_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void createAttempt_when_specification_has_no_questions_throws() {
        QuizSpecification empty = new QuizSpecification(List.of());
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, empty);
        when(quizSessionRepository.findByPublicId(SESSION_PUBLIC_ID)).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> quizAttemptService.createAttempt(SESSION_PUBLIC_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void getAttempt_when_questions_are_open_returns_the_sequence_in_specification_order() {
        List<Long> unorderedQuestionList = List.of(FIRST_QUESTION_ID, THIRD_QUESTION_ID, SECOND_QUESTION_ID);
        QuizSpecification specification = new QuizSpecification(unorderedQuestionList);
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));
        when(answerRepository.findByAttempt(attempt))
                .thenReturn(List.of(new Answer(attempt, FIRST_QUESTION_ID, List.of(1L), Instant.now())));
        // a lookup result carries no order - the service has to arrange it along the specification
        when(questionLookup.findKinds(unorderedQuestionList))
                .thenReturn(singlePickQuestions(SECOND_QUESTION_ID, FIRST_QUESTION_ID, THIRD_QUESTION_ID));

        QuizAttemptDto dto = quizAttemptService.getAttempt(SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID);

        assertThat(dto)
                .usingRecursiveComparison()
                .isEqualTo(new QuizAttemptDto(ATTEMPT_PUBLIC_ID, SESSION_PUBLIC_ID, false,
                        List.of(descriptor(FIRST_QUESTION_ID),
                                descriptor(THIRD_QUESTION_ID),
                                descriptor(SECOND_QUESTION_ID))));
    }

    @Test
    void getAttempt_leaves_out_the_ids_of_the_specification_without_a_question() {
        List<Long> questionIds = List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID);
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, new QuizSpecification(questionIds));
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));
        when(answerRepository.findByAttempt(attempt)).thenReturn(List.of());
        when(questionLookup.findKinds(questionIds)).thenReturn(singlePickQuestions(SECOND_QUESTION_ID));

        QuizAttemptDto dto = quizAttemptService.getAttempt(SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID);

        assertThat(dto)
                .usingRecursiveComparison()
                .isEqualTo(new QuizAttemptDto(ATTEMPT_PUBLIC_ID, SESSION_PUBLIC_ID, false,
                        List.of(descriptor(SECOND_QUESTION_ID))));
    }

    @Test
    void getAttempt_when_attempt_not_found_throws() {
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> quizAttemptService.getAttempt(SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getAttempt_when_attempt_does_not_belong_to_session_throws() {
        QuizSpecification specification = new QuizSpecification(List.of(FIRST_QUESTION_ID));
        QuizSession otherSession = new QuizSession("other-session-id", specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, otherSession);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> quizAttemptService.getAttempt(SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getAttempt_when_all_questions_answered_returns_completed() {
        QuizSpecification specification = new QuizSpecification(List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID));
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        QuizAttemptDto expected = new QuizAttemptDto(ATTEMPT_PUBLIC_ID, SESSION_PUBLIC_ID, true,
                List.of(descriptor(FIRST_QUESTION_ID), descriptor(SECOND_QUESTION_ID)));
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));
        when(answerRepository.findByAttempt(attempt)).thenReturn(List.of(
                new Answer(attempt, FIRST_QUESTION_ID, List.of(1L), Instant.now()),
                new Answer(attempt, SECOND_QUESTION_ID, List.of(1L), Instant.now())));
        when(questionLookup.findKinds(List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID)))
                .thenReturn(singlePickQuestions(FIRST_QUESTION_ID, SECOND_QUESTION_ID));

        QuizAttemptDto dto = quizAttemptService.getAttempt(SESSION_PUBLIC_ID, ATTEMPT_PUBLIC_ID);

        assertThat(dto).usingRecursiveComparison().isEqualTo(expected);
    }

    private static Map<Long, QuestionKind> singlePickQuestions(long... ids) {
        return Arrays.stream(ids).boxed().collect(Collectors.toMap(id -> id, id -> QuestionKind.SINGLE_PICK));
    }

    private static QuestionDescriptorDto descriptor(long id) {
        return new QuestionDescriptorDto(id, QuestionKind.SINGLE_PICK);
    }
}
