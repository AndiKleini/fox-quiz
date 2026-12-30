package com.quizzler.api.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Decides whether a request comes from a trainer (REQ_8): its trainer cookie has to carry the
 * configured secret. Without a secret the access control is inactive and everybody has access.
 */
@Component
public class TrainerAccess {

    public static final String COOKIE_NAME = "quizzler-trainer";

    private static final Logger log = LoggerFactory.getLogger(TrainerAccess.class);

    private final byte[] secret;
    private final boolean active;

    // set by the environment variable TRAINER_SECRET
    public TrainerAccess(@Value("${trainer.secret:}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.active = !secret.isBlank();
        if (active) {
            log.info("Trainer access control is active.");
        } else {
            log.warn("Trainer access control is INACTIVE: TRAINER_SECRET is not set, "
                    + "so everybody can reach the dashboards, the session list and the upload.");
        }
    }

    public boolean isGranted(HttpServletRequest request) {
        if (!active) {
            return true;
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return false;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName()) && isSecret(cookie.getValue())) {
                return true;
            }
        }
        return false;
    }

    private boolean isSecret(String value) {
        // compares in constant time, so that the response time reveals nothing about the secret
        return MessageDigest.isEqual(secret, value.getBytes(StandardCharsets.UTF_8));
    }
}
