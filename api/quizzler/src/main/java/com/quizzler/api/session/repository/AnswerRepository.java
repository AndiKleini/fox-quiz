package com.quizzler.api.session.repository;

import java.util.Collection;
import java.util.List;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizAttempt;
import com.quizzler.api.session.domain.QuizSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnswerRepository extends JpaRepository<Answer, Long> {

    List<Answer> findByAttempt(QuizAttempt attempt);

    /** Answers of the session's attempts for the given questions — the input of the page figures. */
    List<Answer> findByAttemptSessionAndQuestionIdIn(QuizSession session, Collection<Long> questionIds);

    /**
     * Which question each attempt of the session has answered, without loading the answers
     * themselves: the finished figure only needs the pairs, not the selections.
     */
    @Query("select distinct a.attempt.id as attemptId, a.questionId as questionId "
            + "from Answer a where a.attempt.session = :session")
    List<AnsweredQuestion> findAnsweredQuestionsBySession(@Param("session") QuizSession session);

    /** Projection of one (attempt, question) pair. */
    interface AnsweredQuestion {

        Long getAttemptId();

        Long getQuestionId();
    }
}
