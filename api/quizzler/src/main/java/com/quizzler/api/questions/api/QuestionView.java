package com.quizzler.api.questions.api;

import java.util.List;

/**
 * Immutable view of a question, including its solution.
 *
 * @param positiveCategory {@link QuestionType#DECISION} only: label of the category of the
 *                         correct options, {@code null} for the other types
 * @param negativeCategory {@link QuestionType#DECISION} only: label of the category of all
 *                         other options, {@code null} for the other types
 * @param options          the options in their presentation order
 */
public record QuestionView(long id,
                           QuestionType type,
                           String title,
                           String text,
                           String positiveCategory,
                           String negativeCategory,
                           List<OptionView> options) {

    public QuestionView {
        options = List.copyOf(options);
    }
}
