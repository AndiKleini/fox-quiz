package com.quizzler.api.session.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quizzler.api.session.service.AttemptIsNotPartOfSessionException;
import com.quizzler.api.session.service.AttemptNotFoundException;
import com.quizzler.api.session.service.EmptyQuizSpecificationException;
import com.quizzler.api.session.service.QuestionInAttemptNotFoundException;
import com.quizzler.api.session.service.QuestionIsNotPartOfSpecificationException;
import com.quizzler.api.session.service.SessionNotFoundException;

@RestControllerAdvice(assignableTypes = {QuizAttemptController.class})
public class QuizAttemptExceptionHandler {

    @ExceptionHandler(AttemptNotFoundException.class)
    public ResponseEntity<String> handleAttemptNotFound(AttemptNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Attempt not found");
    }

    @ExceptionHandler(QuestionInAttemptNotFoundException.class)
    public ResponseEntity<String> handleQuestionInAttemptNotFound(QuestionInAttemptNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Question not found in attempt");
    }

    @ExceptionHandler (QuestionIsNotPartOfSpecificationException.class)
    public ResponseEntity<String> handleQuestionIsNotPartOfSpecification(QuestionIsNotPartOfSpecificationException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Question is not in specification");     
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<String> handleSessionNotFound(SessionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Session not found");
    }

    @ExceptionHandler(EmptyQuizSpecificationException.class)
    public ResponseEntity<String> handleEmptyQuizSpecification(EmptyQuizSpecificationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Quiz specification has no questions");
    }

    @ExceptionHandler(AttemptIsNotPartOfSessionException.class)
    public ResponseEntity<String> handleAttemptIsNotPartOfSession(AttemptIsNotPartOfSessionException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Attempt does not belong to session");
    }
}
