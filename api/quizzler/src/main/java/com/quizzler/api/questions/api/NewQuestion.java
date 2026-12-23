package com.quizzler.api.questions.api;

import java.util.List;
import java.util.Set;

/**
 * A question to be stored through {@link QuestionCommands}.
 *
 * @param positiveCategory {@link QuestionType#DECISION} only: label of the category of the
 *                         correct options, {@code null} for the other types
 * @param negativeCategory {@link QuestionType#DECISION} only: label of the category of all
 *                         other options, {@code null} for the other types
 * @param options          the option texts in their presentation order
 * @param correctOptions   the option texts that form the solution
 */
public record NewQuestion(QuestionType type,
                          String title,
                          String text,
                          String positiveCategory,
                          String negativeCategory,
                          List<String> options,
                          Set<String> correctOptions) {

    public NewQuestion {
        options = List.copyOf(options);
        correctOptions = Set.copyOf(correctOptions);
    }
}
