package com.quizzler.api.session.controller;

import com.quizzler.api.config.PublicEndpoint;
import com.quizzler.api.session.dto.AnswerDto;
import com.quizzler.api.session.dto.AnswerSubmissionDto;
import com.quizzler.api.session.dto.QuizAttemptDto;
import com.quizzler.api.session.service.AnswerService;
import com.quizzler.api.session.service.QuizAttemptService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/session/{sessionId}/attempt")
public class QuizAttemptController {

    private final QuizAttemptService quizAttemptService;
    private final AnswerService answerService;

    public QuizAttemptController(QuizAttemptService quizAttemptService, AnswerService answerService) {
        this.quizAttemptService = quizAttemptService;
        this.answerService = answerService;
    }

    @PublicEndpoint
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizAttemptDto createAttempt(@PathVariable String sessionId) {
        return quizAttemptService.createAttempt(sessionId);
    }

    @PublicEndpoint
    @GetMapping("/{attemptPublicId}")
    public QuizAttemptDto getAttempt(@PathVariable String sessionId,
                                     @PathVariable String attemptPublicId) {
        return quizAttemptService.getAttempt(sessionId, attemptPublicId);
    }

    @PublicEndpoint
    @PostMapping("/{attemptPublicId}/answer")
    @ResponseStatus(HttpStatus.CREATED)
    public AnswerDto submitAnswer(@PathVariable String sessionId,
                                  @PathVariable String attemptPublicId,
                                  @RequestBody AnswerSubmissionDto submission) {
        return answerService.submitAnswer(attemptPublicId, submission);
    }
}
