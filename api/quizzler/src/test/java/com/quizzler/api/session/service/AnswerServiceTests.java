package com.quizzler.api.session.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.Solution;
import com.quizzler.api.session.dto.AnswerDto;
import com.quizzler.api.session.dto.AnswerSubmissionDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AnswerServiceTests {

    private static final String ATTEMPT_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final String SESSION_PUBLIC_ID = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    private static final long ANSWER_ID = 7L;
    private static final long QUESTION_ID = 42L;
    private static final long SELECTED_OPTION_ID = 3L;
    private static final long CORRECT_OPTION_ID = 2L;

    @Mock
    private QuizAttemptRepository quizAttemptRepository;

    @Mock
    private AnswerRepository answerRepository;

    @Mock
    private QuestionLookup questionLookup;

    @InjectMocks
    private AnswerService answerService;

    @Test
    void submitAnswer_persists_new_answer_and_returns_correct_option() {
        Instant before = Instant.now().minus(1, ChronoUnit.SECONDS);
        AnswerDto expected = new AnswerDto(
                ANSWER_ID, ATTEMPT_PUBLIC_ID, QUESTION_ID, List.of(SELECTED_OPTION_ID), List.of(CORRECT_OPTION_ID), before);
        QuizSpecification specification = new QuizSpecification(List.of(QUESTION_ID));
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));
        when(questionLookup.findSolution(QUESTION_ID)).thenReturn(Optional.of(new Solution(List.of(CORRECT_OPTION_ID))));
        doAnswer(invocation -> {
            List<Answer> answers = (List<Answer>) ReflectionTestUtils.getField(attempt, "answers");
            ReflectionTestUtils.setField(answers.get(0), "id", ANSWER_ID);
            return null;
        }).when(quizAttemptRepository).flush();

        AnswerDto dto = answerService.submitAnswer(
                ATTEMPT_PUBLIC_ID,
                new AnswerSubmissionDto(QUESTION_ID, List.of(SELECTED_OPTION_ID)));

        assertThat(dto).
            usingRecursiveComparison().
            ignoringFields("submittedAt").
            isEqualTo(expected);
        assertThat(dto.getSubmittedAt()).isAfterOrEqualTo(before);
    }

    @Test
    void submitAnswer_when_attempt_not_found_throws() {
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> answerService.submitAnswer(
                ATTEMPT_PUBLIC_ID,
                new AnswerSubmissionDto(QUESTION_ID, List.of(SELECTED_OPTION_ID))))
                .isInstanceOfSatisfying(AttemptNotFoundException.class,
                        ex -> assertThat(ex.getMessage()).contains(ATTEMPT_PUBLIC_ID, "not found"));
    }

    @Test
    void submitAnswer_when_question_not_found_throws() {
        QuizSpecification specification = new QuizSpecification(List.of(QUESTION_ID));
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));
        when(questionLookup.findSolution(QUESTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> answerService.submitAnswer(
                ATTEMPT_PUBLIC_ID,
                new AnswerSubmissionDto(QUESTION_ID, List.of(SELECTED_OPTION_ID))))
                .isInstanceOfSatisfying(QuestionInAttemptNotFoundException.class,
                        ex -> assertThat(ex.getMessage()).contains(QUESTION_ID + "", "not found"));
    }

    @Test
    void submitAnswer_when_question_is_not_part_of_specification_throws() {
        long QUESTION_THAT_IS_NOT_IN_SPECIFICATION = QUESTION_ID + 1;
        QuizSpecification specification = new QuizSpecification(List.of(QUESTION_ID));
        QuizSession session = new QuizSession(SESSION_PUBLIC_ID, specification);
        QuizAttempt attempt = new QuizAttempt(ATTEMPT_PUBLIC_ID, session);
        when(quizAttemptRepository.findByPublicId(ATTEMPT_PUBLIC_ID)).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> answerService.submitAnswer(
                ATTEMPT_PUBLIC_ID,
                new AnswerSubmissionDto(QUESTION_THAT_IS_NOT_IN_SPECIFICATION, List.of(SELECTED_OPTION_ID))))
                .isInstanceOfSatisfying(QuestionIsNotPartOfSpecificationException.class,
                        ex -> assertThat(ex.getMessage()).
                        contains(QUESTION_THAT_IS_NOT_IN_SPECIFICATION + "", "not in specification"));
    }
}
