package com.quizzler.api.repository;

import java.util.Optional;

import com.quizzler.api.domain.QuizAttempt;
import com.quizzler.api.domain.QuizSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    Optional<QuizAttempt> findByPublicId(String publicId);

    /** Number of attempts created for the session — every one of them counts as started. */
    long countBySession(QuizSession session);
}
