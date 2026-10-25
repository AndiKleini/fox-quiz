package com.quizzler.api.session.service;

/**
 * QuestionIsNotPartOfSessionException
 */
public class QuestionIsNotPartOfSessionException extends RuntimeException {

    public QuestionIsNotPartOfSessionException(long questionId) {
        super("Question " + questionId + " is not in session");
    }
}
