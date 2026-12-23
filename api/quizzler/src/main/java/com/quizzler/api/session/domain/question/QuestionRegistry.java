package com.quizzler.api.session.domain.question;

import java.util.List;

/**
 * How the session context brings the questions of an imported session into existence.
 *
 * Like {@link QuestionLookup} it is declared in session's own terms and implemented by the
 * anti-corruption layer in {@code session.acl}.
 */
public interface QuestionRegistry {

    /**
     * Checks a definition without storing anything.
     *
     * @throws InvalidQuestionDefinitionException if it cannot become a question
     */
    void validate(QuestionDefinition definition);

    /**
     * The ids of the defined questions in the given order; questions that do not exist yet are
     * created. Repeating the call yields the same ids. It takes effect immediately and is not
     * part of any transaction of the session context.
     */
    List<Long> register(List<QuestionDefinition> definitions);
}
