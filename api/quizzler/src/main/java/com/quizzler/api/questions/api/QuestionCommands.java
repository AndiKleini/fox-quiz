package com.quizzler.api.questions.api;

import java.util.List;

/** How other contexts bring questions into the catalogue. */
public interface QuestionCommands {

    /**
     * Checks a question without storing it.
     *
     * @throws InvalidQuestionException if the question breaks a rule of its type
     */
    void validate(NewQuestion question);

    /**
     * Stores the questions that do not exist yet and returns the ids of all of them, in the
     * given order. A question exists if one with the same content is stored, so repeating the
     * call, also after it was interrupted, creates no duplicates.
     *
     * Every question is committed on its own.
     *
     * @throws InvalidQuestionException if a question breaks a rule of its type
     */
    List<Long> createIfAbsent(List<NewQuestion> questions);
}
