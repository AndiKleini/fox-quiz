package com.quizzler.api.session.domain.question;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * How the session context obtains the questions it references by id.
 *
 * Declared in session's own terms and implemented by the anti-corruption layer in
 * {@code session.acl}, the only place of the session context that knows the questions context.
 * The batch methods return what they find keyed by question id: arranging the questions in the
 * order of a session, and tolerating ids without a question, is left to the caller.
 */
public interface QuestionLookup {

    /** The solution of a question, empty if there is no question with this id. */
    Optional<Solution> findSolution(long questionId);

    /** The kind of every given question that exists. */
    Map<Long, QuestionKind> findKinds(Collection<Long> questionIds);

    /** Every given question that exists, with its options and solution. */
    Map<Long, SessionQuestion> findQuestions(Collection<Long> questionIds);
}
