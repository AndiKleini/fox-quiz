package com.quizzler.api.session.service;

/**
 * AttemptIsNotPartOfSessionException
 */
public class AttemptIsNotPartOfSessionException extends RuntimeException {

    public AttemptIsNotPartOfSessionException(String attemptPublicId, String sessionPublicId) {
        super("Attempt " + attemptPublicId + " does not belong to session " + sessionPublicId);
    }
}
