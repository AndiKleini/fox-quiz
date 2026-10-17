package com.quizzler.api.session.service;

/**
 * QuestionNotFoundException
 */
public class QuestionNotFoundException extends RuntimeException {
    
    public QuestionNotFoundException(String questionId) {
        super("The questions { " + questionId + " } were not found");
    }
}
