package com.quizzler.api.session.repository;

import com.quizzler.api.session.domain.QuizSpecification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSpecificationRepository extends JpaRepository<QuizSpecification, Long> {
}
