package com.quizzler.api.session.dto;

/**
 * A rule that a session import violates (REQ_11).
 *
 * @param location the JSON path of the violating element, e.g. {@code $[0].questions[2]}
 * @param rule     the violated rule
 */
public record SessionImportViolation(String location, String rule) {
}
