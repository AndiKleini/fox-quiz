package com.quizzler.api.questions.controller;

import com.quizzler.api.config.PublicEndpoint;
import com.quizzler.api.questions.dto.QuestionDto;
import com.quizzler.api.questions.service.QuestionService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/question")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PublicEndpoint
    @GetMapping("/{questionId}")
    public QuestionDto getQuestion(@PathVariable long questionId) {
        QuestionDto dto = questionService.getQuestion(questionId);
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Question " + questionId + " not found");
        }
        return dto;
    }
}
