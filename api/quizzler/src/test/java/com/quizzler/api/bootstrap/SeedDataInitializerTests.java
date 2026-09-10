package com.quizzler.api.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSpecificationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
    private QuizSpecificationRepository quizSpecificationRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @BeforeEach
    void clearDatabase() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        quizSpecificationRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void run_gives_every_seeded_session_a_name() {
        seedDataInitializer.run();

        assertThat(quizSessionRepository.findAll())
                .extracting(QuizSession::getPublicId, QuizSession::getName)
                .containsExactlyInAnyOrder(
                        tuple(SeedDataInitializer.SEED_SESSION_PUBLIC_ID, SeedDataInitializer.SEED_SESSION_NAME),
                        tuple("session-part-1-2", "Workshop Teil 1 und 2"),
                        tuple("isaqb-all", "iSAQB Alle Fragen"),
                        tuple("isaqb-pool", "iSAQB Pool"));
    }

    @Test
    void run_names_a_session_that_was_seeded_before_the_names_existed() {
        seedDataInitializer.run();
        unname("isaqb-pool");

        // the seeder skips a session it already finds - the name has to be filled in anyway
        seedDataInitializer.run();

        assertThat(nameOf("isaqb-pool")).isEqualTo("iSAQB Pool");
    }

    @Test
    void run_never_overwrites_a_name_that_was_changed() {
        seedDataInitializer.run();
        rename("isaqb-pool", "Fragensammlung für Freitag");

        seedDataInitializer.run();

        assertThat(nameOf("isaqb-pool")).isEqualTo("Fragensammlung für Freitag");
    }

    @Test
    void run_twice_does_not_duplicate_a_session() {
        seedDataInitializer.run();
        seedDataInitializer.run();

        assertThat(quizSessionRepository.findAll()).hasSize(4);
    }

    private void unname(String publicId) {
        rename(publicId, null);
    }

    private void rename(String publicId, String name) {
        QuizSession session = quizSessionRepository.findByPublicId(publicId).orElseThrow();
        session.setName(name);
        quizSessionRepository.save(session);
    }

    private String nameOf(String publicId) {
        return quizSessionRepository.findByPublicId(publicId).orElseThrow().getName();
    }
}
