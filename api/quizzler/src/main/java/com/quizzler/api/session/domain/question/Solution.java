package com.quizzler.api.session.domain.question;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;

/**
 * The options a quizzer has to select to solve a question. For a decision question these are the
 * options of its positive category, which is exactly what the selection of an answer carries.
 *
 * @param optionIds the ids of the options, in the presentation order of the question
 */
public record Solution(List<Long> optionIds) {

    public Solution {
        optionIds = List.copyOf(optionIds);
    }

    /**
     * All-or-nothing: a selection solves the question exactly when it holds every option of the
     * solution and no other one. The order of the selection does not matter, and a partially
     * correct selection does not solve the question.
     */
    public boolean isSolvedBy(Collection<Long> selectedOptionIds) {
        return new HashSet<>(optionIds).equals(new HashSet<>(selectedOptionIds));
    }
}
