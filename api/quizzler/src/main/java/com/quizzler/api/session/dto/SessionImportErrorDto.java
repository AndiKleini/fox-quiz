package com.quizzler.api.session.dto;

import java.util.List;

/** Why an import was rejected (REQ_11): every violated rule and where it is violated. */
public record SessionImportErrorDto(List<SessionImportViolation> violations) {
}
