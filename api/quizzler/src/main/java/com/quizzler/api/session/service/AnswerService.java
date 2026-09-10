package com.quizzler.api.session.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.Solution;
import com.quizzler.api.session.dto.AnswerDto;
import com.quizzler.api.session.dto.AnswerSubmissionDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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

    public AnswerDto submitAnswer(String attemptPublicId, AnswerSubmissionDto submission) {
        QuizAttempt attempt = quizAttemptRepository.findByPublicId(attemptPublicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Attempt " + attemptPublicId + " not found"));

        Solution solution = questionLookup.findSolution(submission.getQuestionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Question " + submission.getQuestionId() + " not found"));

        Answer answer = new Answer(
                attempt,
                submission.getQuestionId(),
                submission.getSelectedOptionIds(),
                Instant.now());
        return toDto(answerRepository.save(answer), solution.optionIds());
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
