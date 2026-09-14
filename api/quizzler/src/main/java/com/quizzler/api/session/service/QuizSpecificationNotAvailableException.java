package com.quizzler.api.session.service;

/**
 * QuizSpecificationNotAvailableException
 */
public class QuizSpecificationNotAvailableException extends RuntimeException {

    public QuizSpecificationNotAvailableException() {
        super("No quiz specification available to assign to a session");
    }
}
