package com.quizzler.api.session.service;

/**
 * AttemptNotFoundException
 */
public class AttemptNotFoundException extends RuntimeException {

    public AttemptNotFoundException(String publicAttemptId) {
        super("Attempt " + publicAttemptId + " not found");
    }
}
