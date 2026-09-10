package com.quizzler.api.questions.controller;

import com.quizzler.api.questions.dto.QuestionDto;
import com.quizzler.api.questions.service.QuestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/question")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping("/{questionId}")
    public QuestionDto getQuestion(@PathVariable long questionId) {
        return questionService.getQuestion(questionId);
    }
}
