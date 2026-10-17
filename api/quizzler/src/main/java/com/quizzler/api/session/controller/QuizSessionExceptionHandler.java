package com.quizzler.api.session.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quizzler.api.session.service.QuizSpecificationNotAvailableException;
import com.quizzler.api.session.service.SessionNotFoundException;

@RestControllerAdvice(assignableTypes = {QuizSessionController.class})
public class QuizSessionExceptionHandler {

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<String> handleSessionNotFound(SessionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Session not found");
    }

    @ExceptionHandler(QuizSpecificationNotAvailableException.class)
    public ResponseEntity<String> handleQuizSpecificationNotAvailable(QuizSpecificationNotAvailableException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ex.getMessage());
    }
}
