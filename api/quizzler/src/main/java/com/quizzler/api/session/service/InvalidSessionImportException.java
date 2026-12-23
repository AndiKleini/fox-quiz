package com.quizzler.api.session.service;

import java.util.List;

import com.quizzler.api.session.dto.SessionImportViolation;

/** An import violates the schema or a rule the schema cannot express. Nothing was stored. */
public class InvalidSessionImportException extends RuntimeException {

    private final List<SessionImportViolation> violations;

    public InvalidSessionImportException(List<SessionImportViolation> violations) {
        super("Invalid session import: " + violations);
        this.violations = List.copyOf(violations);
    }

    /** Every violated rule and where it is violated. */
    public List<SessionImportViolation> getViolations() {
        return violations;
    }
}
