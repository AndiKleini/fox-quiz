package com.quizzler.api.session.service;

/**
 * SessionNotFoundException
 */
public class SessionNotFoundException extends RuntimeException {

    public SessionNotFoundException(String sessionPublicId) {
        super("Session " + sessionPublicId + " not found");
    }
}
