package com.quizzler.api.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.quizzler.api.domain.Answer;
import com.quizzler.api.domain.Question;
import com.quizzler.api.domain.QuizAttempt;
import com.quizzler.api.dto.AnswerDto;
import com.quizzler.api.dto.AnswerSubmissionDto;
import com.quizzler.api.repository.AnswerRepository;
import com.quizzler.api.repository.QuestionRepository;
import com.quizzler.api.repository.QuizAttemptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnswerService {

    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;
    private final QuestionRepository questionRepository;

    public AnswerService(QuizAttemptRepository quizAttemptRepository,
                         AnswerRepository answerRepository,
                         QuestionRepository questionRepository) {
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.questionRepository = questionRepository;
    }

    public AnswerDto submitAnswer(String attemptPublicId, AnswerSubmissionDto submission) {
        QuizAttempt attempt = quizAttemptRepository.findByPublicId(attemptPublicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Attempt " + attemptPublicId + " not found"));

        Question question = questionRepository.findById(submission.getQuestionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Question " + submission.getQuestionId() + " not found"));

        Answer answer = new Answer(
                attempt,
                submission.getQuestionId(),
                submission.getSelectedOptionIds(),
                Instant.now());
        return toDto(answerRepository.save(answer), question.getCorrectOptionIds());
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
