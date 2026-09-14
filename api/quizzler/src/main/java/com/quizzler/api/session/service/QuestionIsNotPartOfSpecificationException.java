package com.quizzler.api.session.service;

/**
 * QuestionIsNotPartOfSpecification
 */
public class QuestionIsNotPartOfSpecificationException extends RuntimeException {

    public QuestionIsNotPartOfSpecificationException(long questionId) {
        super("Question " + questionId + " is not in specification");
    }
}
