package com.quizzler.api.session.service;

import java.util.List;

import com.quizzler.api.session.dto.SessionImportViolation;

/** An import uses a name that already belongs to a session with a different id (REQ_10). */
public class SessionNameAlreadyUsedException extends RuntimeException {

    private final List<SessionImportViolation> violations;

    public SessionNameAlreadyUsedException(List<SessionImportViolation> violations) {
        super("Session name already used: " + violations);
        this.violations = List.copyOf(violations);
    }

    /** Every name that is already used, and where it occurs. */
    public List<SessionImportViolation> getViolations() {
        return violations;
    }
}
