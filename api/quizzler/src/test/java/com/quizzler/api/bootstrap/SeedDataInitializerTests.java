package com.quizzler.api.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The names the seed data gives its sessions (REQ_7). Without them every seeded session would
 * be listed under its public id, which the session list tolerates but nobody can recognise.
 */
@SpringBootTest
public class SeedDataInitializerTests {

    @Autowired
    private SeedDataInitializer seedDataInitializer;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void clearDatabase() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void run_gives_every_seeded_session_a_name() {
        seedDataInitializer.run();

        assertThat(quizSessionRepository.findAll())
                .extracting(QuizSession::getPublicId, QuizSession::getName)
                .containsExactlyInAnyOrder(
                        tuple("11111111-2222-3333-4444-555555555555", "Beispiel-Session"),
                        tuple("session-part-1-2", "Workshop Teil 1 und 2"),
                        tuple("isaqb-all", "iSAQB Alle Fragen"),
                        tuple("isaqb-pool", "iSAQB Pool"));
    }

    @Test
    void run_never_overwrites_a_session_that_was_changed() {
        seedDataInitializer.run();
        transactionTemplate.executeWithoutResult(status ->
                quizSessionRepository.findByPublicId("isaqb-pool").orElseThrow()
                        .replaceWith("Fragensammlung für Freitag", List.of()));

        seedDataInitializer.run();

        assertThat(nameOf("isaqb-pool")).isEqualTo("Fragensammlung für Freitag");
    }

    @Test
    void run_seeds_every_question_with_a_key_so_that_an_import_recognises_it() {
        seedDataInitializer.run();

        assertThat(questionRepository.findAll())
                .hasSize(4 + 5 + 38 + 45)
                .allSatisfy(question -> assertThat(question.getContentKey()).isNotNull());
    }

    @Test
    void run_twice_does_not_duplicate_a_session() {
        seedDataInitializer.run();
        seedDataInitializer.run();

        assertThat(quizSessionRepository.findAll()).hasSize(4);
    }

    private String nameOf(String publicId) {
        return quizSessionRepository.findByPublicId(publicId).orElseThrow().getName();
    }
}
