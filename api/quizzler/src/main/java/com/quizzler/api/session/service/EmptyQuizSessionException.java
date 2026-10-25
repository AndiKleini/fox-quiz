package com.quizzler.api.session.service;

/**
 * EmptyQuizSessionException
 */
public class EmptyQuizSessionException extends RuntimeException {

    public EmptyQuizSessionException(String sessionPublicId) {
        super("Session " + sessionPublicId + " has no questions");
    }
}
