package com.quizzler.api.session.service;

/**
 * QuestionIsNotPartOfSpecification
 */
public class QuestionIsNotPartOfSpecification extends RuntimeException {

    public QuestionIsNotPartOfSpecification(long questionId) {
        super("Question " + questionId + " is not in specification");
    }
}
