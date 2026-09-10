package com.quizzler.api.questions.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionQueries {

    Optional<QuestionView> findById(long questionId);

    /** Views of the given questions, in no particular order. Ids without a question are left out. */
    List<QuestionView> findAllById(Collection<Long> questionIds);
}
