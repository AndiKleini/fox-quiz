package com.quizzler.api.session.domain.question;

/**
 * The kind of a question as far as a session is concerned: it decides how a quizzer answers the
 * question. Translated from the question type of the questions context by the anti-corruption
 * layer. The constant names are part of the wire format and must not be renamed.
 */
public enum QuestionKind {
    SINGLE_PICK,
    MULTI_PICK,
    DECISION, UNKNOWN
}
