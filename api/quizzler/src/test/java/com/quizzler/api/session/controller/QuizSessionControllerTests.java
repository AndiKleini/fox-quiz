package com.quizzler.api.session.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class QuizSessionControllerTests {

    private static final String SESSION = "/session";
    private static final String SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    private static final long SEEDED_QUESTION_ID = 99L;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @BeforeEach
    void seedTestData() {
        // the tests share one database, so other test classes may have left attempts behind
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
    }

    @Test
    public void getSession_when_exists_returns_dto_with_question_count(@Autowired WebTestClient webTestClient) {
        quizSessionRepository.save(new QuizSession(SESSION_PUBLIC_ID, "Session", List.of(SEEDED_QUESTION_ID)));
        SessionListItemDto expected = new SessionListItemDto(SESSION_PUBLIC_ID, "Session", 1);

        webTestClient.get().uri(SESSION + "/{publicId}", SESSION_PUBLIC_ID).exchange()
                .expectStatus().isOk()
                .expectBody(SessionListItemDto.class)
                .value(dto -> assertThat(dto).usingRecursiveComparison().isEqualTo(expected));
    }

    @Test
    public void getSession_when_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri(SESSION + "/{publicId}", SESSION_PUBLIC_ID).exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class)
                .isEqualTo("Session not found");
    }
}
