package com.quizzler.api.questions.repository;

import java.util.Optional;

import com.quizzler.api.questions.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    Optional<Question> findByContentKey(String contentKey);
}
