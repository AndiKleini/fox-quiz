package com.quizzler.api.session.domain.question;

import java.util.List;
import java.util.Set;

/**
 * A question as an imported session defines it. It has no id yet, {@link QuestionRegistry} provides
 * one. Two definitions are equal exactly if they define the same question.
 *
 * @param options        the option texts in their presentation order
 * @param correctOptions the option texts that form the solution, in no particular order
 */
public record QuestionDefinition(QuestionKind kind,
                                 String title,
                                 String text,
                                 String positiveCategory,
                                 String negativeCategory,
                                 List<String> options,
                                 Set<String> correctOptions) {

    public QuestionDefinition {
        options = List.copyOf(options);
        correctOptions = Set.copyOf(correctOptions);
    }
}
