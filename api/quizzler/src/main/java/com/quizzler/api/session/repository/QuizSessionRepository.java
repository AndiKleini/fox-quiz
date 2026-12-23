package com.quizzler.api.session.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.quizzler.api.session.domain.QuizSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * The single query surface over {@code quiz_session} — the quizzer's lookup by public id and
 * the trainer's session list of REQ_7 share it, because one aggregate keeps one repository.
 *
 * The list is served through {@link JpaSpecificationExecutor}: its search term carries an
 * arbitrary number of words that all have to match, which is a predicate built at runtime
 * rather than a fixed query string.
 */
public interface QuizSessionRepository extends JpaRepository<QuizSession, Long>,
        JpaSpecificationExecutor<QuizSession> {

    Optional<QuizSession> findByPublicId(String publicId);

    /** Whether the name belongs to a session other than the given one (REQ_10). */
    boolean existsByNameAndPublicIdNot(String name, String publicId);

    /**
     * Number of questions of each given session (REQ_7).
     *
     * Counted in one query for the whole slice on purpose: the question ids are a lazy
     * element collection, so reading them per listed session would cost one select each.
     */
    @Query("select session.id as sessionId, size(session.questionIds) as questionCount "
            + "from QuizSession session "
            + "where session.id in :sessionIds")
    List<SessionQuestionCount> countQuestionsBySessionIds(@Param("sessionIds") Collection<Long> sessionIds);

    /** Projection of one session and the number of its questions. */
    interface SessionQuestionCount {

        Long getSessionId();

        int getQuestionCount();
    }
}
