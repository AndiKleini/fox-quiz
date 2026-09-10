package com.quizzler.api.session.domain.question;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A question as the session context sees it: what a session needs to know about a question of
 * its specification, together with the solution. Not an entity of the session context — it is
 * obtained through {@link QuestionLookup} and referenced by id only.
 *
 * @param positiveCategory label of the first category of a {@link QuestionKind#DECISION}
 *                         question, {@code null} for the other kinds
 * @param negativeCategory label of the second category of a {@link QuestionKind#DECISION}
 *                         question, {@code null} for the other kinds
 * @param options          the options in their presentation order
 */
public record SessionQuestion(long questionId,
                              QuestionKind kind,
                              String title,
                              String text,
                              String positiveCategory,
                              String negativeCategory,
                              List<SessionOption> options) {

    public SessionQuestion {
        options = List.copyOf(options);
    }

    public Solution solution() {
        return new Solution(options.stream()
                .filter(SessionOption::partOfSolution)
                .map(SessionOption::optionId)
                .collect(Collectors.toList()));
    }
}
