package com.quizzler.api.session.service;

/**
 * EmptyQuizSpecificationException
 */
public class EmptyQuizSpecificationException extends RuntimeException {

    public EmptyQuizSpecificationException(String sessionPublicId) {
        super("Quiz specification for session " + sessionPublicId + " has no questions");
    }
}
