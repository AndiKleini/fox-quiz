package com.quizzler.api.session.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quizzler.api.session.service.AttemptNotFoundException;
import com.quizzler.api.session.service.QuestionInAttemptNotFoundException;

@RestControllerAdvice(assignableTypes = {QuizAttemptController.class})
public class QuizAttemptExceptionHandler {

    @ExceptionHandler(AttemptNotFoundException.class)
    public ResponseEntity<String> handleAttemptNotFound(AttemptNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    @ExceptionHandler(QuestionInAttemptNotFoundException.class)
    public ResponseEntity<String> handleQuestionInAttemptNotFound(QuestionInAttemptNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ex.getMessage());
    }
}
