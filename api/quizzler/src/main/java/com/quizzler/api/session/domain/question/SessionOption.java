package com.quizzler.api.session.domain.question;

/**
 * An option of a {@link SessionQuestion}.
 *
 * @param partOfSolution whether selecting the option is part of the question's {@link Solution}
 */
public record SessionOption(long optionId, String text, boolean partOfSolution) {
}
