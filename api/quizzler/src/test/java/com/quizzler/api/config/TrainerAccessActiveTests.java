package com.quizzler.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.dto.QuizAttemptDto;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "trainer.secret=s3cret")
@AutoConfigureWebTestClient
public class TrainerAccessActiveTests {

    private static final String SECRET = "s3cret";
    private static final String SESSION_ID = "session-1";
    private static final String UI_ORIGIN = "http://localhost:4200";

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private SinglePickQuestion question;

    @BeforeEach
    void seedTestData() {
        deleteTestData();
        SinglePickQuestion singlePick = new SinglePickQuestion("Title", "Text");
        singlePick.addOption(new QuestionOption("Correct option", OptionState.CORRECT));
        singlePick.addOption(new QuestionOption("Wrong option", OptionState.INCORRECT));
        question = questionRepository.save(singlePick);
        quizSessionRepository.save(new QuizSession(SESSION_ID, "Session", List.of(question.getId())));
    }

    @AfterEach
    void deleteTestData() {
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        questionRepository.deleteAll();
    }

    /** Fails for every new public endpoint, so that opening one stays a deliberate decision. */
    @Test
    public void exactly_the_endpoints_of_the_quiz_flow_are_public() {
        Set<String> publicEndpoints = handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().hasMethodAnnotation(PublicEndpoint.class))
                .map(entry -> entry.getKey().getMethodsCondition().getMethods() + " "
                        + entry.getKey().getPatternValues())
                .collect(Collectors.toSet());

        assertThat(publicEndpoints).containsExactlyInAnyOrder(
                "[GET] [/session/{publicId}]",
                "[POST] [/session/{sessionId}/attempt]",
                "[GET] [/session/{sessionId}/attempt/{attemptPublicId}]",
                "[POST] [/session/{sessionId}/attempt/{attemptPublicId}/answer]",
                "[GET] [/question/{questionId}]");
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /trainer-access",
            "GET, /session",
            "POST, /session",
            "GET, /session/session-1/dashboard",
            "GET, /session/unknown/dashboard",
            "GET, /session/session-1/dashboard/questions",
            "GET, /session/unknown/dashboard/questions",
            "GET, /session/session-1/dashboard/questions?page=-1",
            "GET, /error",
            "GET, /no-such-address"})
    public void a_protected_endpoint_answers_an_empty_401_without_or_with_a_wrong_cookie(String method, String uri) {
        for (String cookie : new String[] {null, "wrong"}) {
            WebTestClient.RequestBodySpec request = request(method, uri);
            if (cookie != null) {
                request.cookie(TrainerAccess.COOKIE_NAME, cookie);
            }
            request.exchange().expectStatus().isUnauthorized().expectBody().isEmpty();
        }
    }

    @Test
    public void an_import_without_access_stores_nothing() {
        webTestClient.post().uri("/session").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(importOf("imported")).exchange()
                .expectStatus().isUnauthorized();

        assertThat(quizSessionRepository.findByPublicId("imported")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "/trainer-access, 204",
            "/session, 200",
            "/session/session-1/dashboard, 200",
            "/session/unknown/dashboard, 404",
            "/session/session-1/dashboard/questions, 200",
            "/no-such-address, 404"})
    public void with_the_cookie_a_protected_endpoint_answers_as_usual(String uri, int status) {
        webTestClient.get().uri(uri).cookie(TrainerAccess.COOKIE_NAME, SECRET).exchange()
                .expectStatus().isEqualTo(status);
    }

    @Test
    public void with_the_cookie_sessions_can_be_imported() {
        webTestClient.post().uri("/session").cookie(TrainerAccess.COOKIE_NAME, SECRET)
                .contentType(MediaType.APPLICATION_JSON).bodyValue(importOf("imported")).exchange()
                .expectStatus().isOk();

        assertThat(quizSessionRepository.findByPublicId("imported")).isPresent();
    }

    @Test
    public void the_complete_quiz_flow_works_without_the_cookie() {
        webTestClient.get().uri("/session/{id}", SESSION_ID).exchange().expectStatus().isOk();
        QuizAttemptDto attempt = webTestClient.post().uri("/session/{id}/attempt", SESSION_ID).exchange()
                .expectStatus().isCreated()
                .expectBody(QuizAttemptDto.class).returnResult().getResponseBody();
        String attemptId = quizAttemptRepository.findAll().get(0).getPublicId();
        assertThat(attempt).isNotNull();
        webTestClient.get().uri("/session/{id}/attempt/{attempt}", SESSION_ID, attemptId).exchange()
                .expectStatus().isOk();
        webTestClient.get().uri("/question/{id}", question.getId()).exchange().expectStatus().isOk();
        webTestClient.post().uri("/session/{id}/attempt/{attempt}/answer", SESSION_ID, attemptId)
                .bodyValue(Map.of("questionId", question.getId(), "selectedOptionIds", question.getCorrectOptionIds()))
                .exchange().expectStatus().isCreated();
    }

    @Test
    public void errors_of_public_endpoints_are_not_turned_into_401() {
        webTestClient.get().uri("/session/unknown").exchange().expectStatus().isNotFound();
        // rendered by an error dispatch
        webTestClient.get().uri("/question/999999").exchange().expectStatus().isNotFound()
                .expectBody().jsonPath("$.status").isEqualTo(404);
        webTestClient.get().uri("/question/no-number").exchange().expectStatus().isBadRequest()
                .expectBody().jsonPath("$.status").isEqualTo(400);
    }

    @Test
    public void the_ui_on_another_origin_may_send_the_cookie_and_can_read_the_401() {
        webTestClient.get().uri("/trainer-access").header("Origin", UI_ORIGIN).exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", UI_ORIGIN)
                .expectHeader().valueEquals("Access-Control-Allow-Credentials", "true");
    }

    @Test
    public void the_preflight_of_a_protected_endpoint_needs_no_cookie() {
        webTestClient.options().uri("/session").header("Origin", UI_ORIGIN)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", UI_ORIGIN);
    }

    @ParameterizedTest
    @CsvSource({
            "http://localhost:4200, DELETE, content-type",
            "http://localhost:4200, POST, x-other",
            "http://evil.example, POST, content-type"})
    public void a_preflight_beyond_what_the_ui_needs_is_rejected(String origin, String method, String header) {
        webTestClient.options().uri("/session").header("Origin", origin)
                .header("Access-Control-Request-Method", method)
                .header("Access-Control-Request-Headers", header).exchange()
                .expectStatus().isForbidden()
                .expectHeader().doesNotExist("Access-Control-Allow-Origin");
    }

    private WebTestClient.RequestBodySpec request(String method, String uri) {
        WebTestClient.RequestBodySpec request = webTestClient.method(HttpMethod.valueOf(method)).uri(uri);
        if ("POST".equals(method)) {
            request.contentType(MediaType.APPLICATION_JSON).bodyValue(importOf("imported"));
        }
        return request;
    }

    private static List<Map<String, Object>> importOf(String sessionId) {
        return List.of(Map.of("sessionId", sessionId, "name", "Imported", "questions", List.of(Map.of(
                "type", "SINGLE_PICK", "title", "Title", "text", "Text",
                "options", List.of("A", "B"), "correctOptions", List.of("A")))));
    }
}
