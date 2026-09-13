package com.quizzler.api.session.service;

/**
 * QuestionInAttemptNotFoundException
 */
public class QuestionInAttemptNotFoundException extends RuntimeException {
    public QuestionInAttemptNotFoundException(long questionId, String attemptPublicId) {
        super("Question " + questionId + " not found in attempt " + attemptPublicId);
    }
}
