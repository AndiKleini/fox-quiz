package com.quizzler.api.session.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javax.transaction.Transactional;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.Solution;
import com.quizzler.api.session.dto.AnswerDto;
import com.quizzler.api.session.dto.AnswerSubmissionDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import org.springframework.stereotype.Service;

@Service
public class AnswerService {

    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;
    private final QuestionLookup questionLookup;

    public AnswerService(QuizAttemptRepository quizAttemptRepository,
                         AnswerRepository answerRepository,
                         QuestionLookup questionLookup) {
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.questionLookup = questionLookup;
    }

    @Transactional 
    public AnswerDto submitAnswer(String attemptPublicId, AnswerSubmissionDto submission) {
        QuizAttempt attempt = quizAttemptRepository.findByPublicId(attemptPublicId)
                .orElseThrow(() -> new AttemptNotFoundException(attemptPublicId));

        if (!attempt.getSession().contains(submission.getQuestionId())) {
            throw new QuestionIsNotPartOfSpecificationException(submission.getQuestionId());
        }

        Solution solution = questionLookup.findSolution(submission.getQuestionId())
                .orElseThrow(() -> new QuestionInAttemptNotFoundException(submission.getQuestionId(), attemptPublicId));

        Answer answer = new Answer(
                attempt,
                submission.getQuestionId(),
                submission.getSelectedOptionIds(),
                Instant.now());

        attempt.addAnswer(answer);
        quizAttemptRepository.flush();

        return toDto(answer, solution.optionIds());
    }

    private AnswerDto toDto(Answer answer, List<Long> correctOptionIds) {
        return new AnswerDto(
                answer.getId(),
                answer.getAttempt().getPublicId(),
                answer.getQuestionId(),
                new ArrayList<>(answer.getSelectedOptionIds()),
                correctOptionIds,
                answer.getSubmittedAt());
    }
}
