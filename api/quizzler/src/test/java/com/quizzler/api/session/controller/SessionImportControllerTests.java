package com.quizzler.api.session.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.dto.SessionImportViolation;
import com.quizzler.api.session.dto.SessionImportErrorDto;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.transaction.support.TransactionTemplate;

/** The import of sessions (REQ_11) end to end. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class SessionImportControllerTests {

    @SpyBean
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeEach
    void clearDatabase() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void import_creates_the_sessions_with_their_questions_in_the_order_of_the_file() {
        upload(session("s-1", "Ürsprung", single("Q1"), decision("Q2")), session("s-2", "Second", single("Q3")))
                .expectStatus().isOk()
                .expectBodyList(SessionListItemDto.class)
                .value(sessions -> assertThat(sessions)
                        .extracting(SessionListItemDto::getPublicId, SessionListItemDto::getName,
                                SessionListItemDto::getQuestionCount)
                        .containsExactly(tuple("s-1", "Ürsprung", 2), tuple("s-2", "Second", 1)));

        assertThat(titlesOf("s-1")).containsExactly("Q1", "Q2");
        assertThat(titlesOf("s-2")).containsExactly("Q3");
    }

    @Test
    void import_of_the_same_file_twice_changes_nothing() {
        Map<String, Object> session = session("s-1", "First", single("Q1"), decision("Q2"));
        upload(session).expectStatus().isOk();
        List<Long> questionIds = questionIdsOf("s-1");

        upload(session).expectStatus().isOk();

        assertThat(quizSessionRepository.count()).isEqualTo(1);
        assertThat(questionRepository.count()).isEqualTo(2);
        assertThat(questionIdsOf("s-1")).isEqualTo(questionIds);
    }

    @Test
    void import_of_a_changed_file_replaces_name_and_questions_and_keeps_the_unchanged_ones() {
        upload(session("s-1", "Before", single("Q1"), single("Q2"), single("Q3"))).expectStatus().isOk();
        List<Long> before = questionIdsOf("s-1");

        upload(session("s-1", "After", single("Q3"), single("Q1"), single("Q2 corrected"))).expectStatus().isOk();

        assertThat(quizSessionRepository.findByPublicId("s-1").orElseThrow().getName()).isEqualTo("After");
        assertThat(titlesOf("s-1")).containsExactly("Q3", "Q1", "Q2 corrected");
        assertThat(questionIdsOf("s-1")).startsWith(before.get(2), before.get(0));
        // answers may still refer to the replaced question
        assertThat(questionRepository.existsById(before.get(1))).isTrue();
    }

    @Test
    void import_is_accepted_when_the_session_already_has_attempts() {
        upload(session("s-1", "First", single("Q1"))).expectStatus().isOk();
        webTestClient.post().uri("/session/s-1/attempt").exchange().expectStatus().is2xxSuccessful();

        upload(session("s-1", "First", single("Q2"))).expectStatus().isOk();

        assertThat(quizAttemptRepository.count()).isEqualTo(1);
        assertThat(titlesOf("s-1")).containsExactly("Q2");
    }

    @Test
    void import_interrupted_between_questions_and_session_is_completed_by_repeating_it() {
        Map<String, Object> session = session("s-1", "First", single("Q1"), single("Q2"));
        doThrow(new DataAccessResourceFailureException("connection lost"))
                .when(quizSessionRepository).save(any(QuizSession.class));

        upload(session).expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(questionRepository.count()).isEqualTo(2);
        assertThat(quizSessionRepository.count()).isZero();
        reset(quizSessionRepository);

        upload(session).expectStatus().isOk();
        assertThat(questionRepository.count()).isEqualTo(2);
        assertThat(titlesOf("s-1")).containsExactly("Q1", "Q2");
    }

    @Test
    void import_of_the_same_file_concurrently_creates_no_duplicates() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            Callable<HttpStatus> upload = () -> upload(session("s-1", "First", single("Q1"), single("Q2")))
                    .returnResult(String.class).getStatus();
            for (Future<HttpStatus> status : executor.invokeAll(List.of(upload, upload, upload, upload))) {
                assertThat(status.get()).isEqualTo(HttpStatus.OK);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(quizSessionRepository.count()).isEqualTo(1);
        assertThat(questionRepository.count()).isEqualTo(2);
    }

    @Test
    void import_names_every_violated_constraint_with_its_location() {
        String file = """
                [ { "sessionId": "not valid", "questions": [
                    { "title": " ", "text": "Text", "type": "SINGLE_PICK", "options": ["a", " "], "correctOptions": ["a"] },
                    { "title": "Q2", "text": "Text", "options": ["a"] }
                ] } ]
                """;

        post(file.getBytes(StandardCharsets.UTF_8)).expectStatus().isBadRequest()
                .expectBody(SessionImportErrorDto.class)
                .value(error -> assertThat(error.violations()).containsExactly(
                        new SessionImportViolation("$[0].name", "is required and must not be blank"),
                        new SessionImportViolation("$[0].questions[0].options[1]", "must not be blank"),
                        new SessionImportViolation("$[0].questions[0].title", "is required and must not be blank"),
                        new SessionImportViolation("$[0].questions[1].correctOptions", "is required"),
                        new SessionImportViolation("$[0].questions[1].options", "must contain at least 2 options"),
                        new SessionImportViolation("$[0].questions[1].type", "is required"),
                        new SessionImportViolation("$[0].sessionId", "may only contain letters, digits, '-' and '_'")));
    }

    @Test
    void import_when_a_rule_of_the_question_type_is_violated_then_the_question_is_located() {
        assertRejected(List.of(session("s-1", "First", single("Q0"), question("Q1", "DECISION", List.of("a")))),
                "$[0].questions[1]", "a DECISION question must name both categories");
        assertRejected(List.of(session("s-1", "First", question("Q1", "SINGLE_PICK", List.of("a", "b")))),
                "$[0].questions[0]", "a SINGLE_PICK question must have exactly one correct option");
    }

    @Test
    void import_when_the_structure_is_wrong_then_the_element_is_located() {
        String rule = "must be SINGLE_PICK, MULTI_PICK or DECISION";
        assertRejected(List.of(session("s-1", "First", with(single("Q1"), "type", "SINGLE"))),
                "$[0].questions[0].type", rule);
        assertRejected(List.of(session("s-1", "First", with(single("Q1"), "type", 0))),
                "$[0].questions[0].type", rule);
        assertRejected(List.of(session("s-1", "First", with(single("Q1"), "options", "a"))),
                "$[0].questions[0].options", "has the wrong data type");
        assertRejected(List.of(session("s-1", "First", with(single("Q1"), "extra", 1))),
                "$[0].questions[0].extra", "is not an allowed property");
        assertRejected(List.of(with(session("s-1", "First", single("Q1")), "extra", 1)),
                "$[0].extra", "is not an allowed property");
    }

    /**
     * The schema documents the contract for the authors of session files, but the API does not use
     * it. This keeps the two from drifting apart.
     */
    @Test
    void import_accepts_exactly_what_the_documented_schema_accepts() throws Exception {
        JsonSchema schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
                .getSchema(new ClassPathResource("session-upload.schema.json").getInputStream());
        Map<String, Object> valid = session("s-1", "First", single("Q1"));
        List<Object> imports = new ArrayList<>(List.of(
                List.of(valid),
                List.of(session("s-1", "First", decision("Q1"), question("Q2", "MULTI_PICK", List.of("a", "b")))),
                List.of(session("s-1", "n".repeat(255), with(single("Q1"), "text", "t".repeat(2000)))),
                List.of(), valid, List.of("text"), Collections.singletonList(null),
                List.of(with(valid, "extra", 1)),
                List.of(with(valid, "sessionId", "a/b")), List.of(with(valid, "sessionId", "")),
                List.of(with(valid, "sessionId", "s".repeat(256))),
                List.of(with(valid, "name", " ")), List.of(with(valid, "name", "n".repeat(256))),
                List.of(with(valid, "questions", List.of())),
                List.of(with(valid, "questions", Collections.singletonList(null)))));
        for (String property : List.of("sessionId", "name", "questions")) {
            imports.add(List.of(with(valid, property, null)));
            imports.add(List.of(without(valid, property)));
        }
        List<Map<String, Object>> questions = new ArrayList<>(List.of(
                with(single("Q1"), "extra", 1), with(single("Q1"), "type", "UNKNOWN"), with(single("Q1"), "type", 0),
                with(single("Q1"), "title", "t".repeat(256)), with(single("Q1"), "text", "t".repeat(2001)),
                with(single("Q1"), "options", List.of("a")), with(single("Q1"), "options", List.of("a", "a")),
                with(single("Q1"), "options", List.of("a", " ")),
                with(single("Q1"), "options", List.of("a", "o".repeat(1000))),
                with(single("Q1"), "options", List.of("a", "o".repeat(1001))),
                with(single("Q1"), "options", Arrays.asList("a", null)),
                with(single("Q1"), "correctOptions", List.of("a", "a")),
                with(single("Q1"), "correctOptions", List.of()), with(single("Q1"), "correctOptions", List.of("a", "b")),
                with(single("Q1"), "positiveCategory", "yes"),
                question("Q1", "MULTI_PICK", List.of("a")),
                with(decision("Q1"), "negativeCategory", " "), without(decision("Q1"), "positiveCategory"),
                with(decision("Q1"), "positiveCategory", "c".repeat(256))));
        for (String property : List.of("title", "text", "type", "options", "correctOptions")) {
            questions.add(with(single("Q1"), property, null));
            questions.add(without(single("Q1"), property));
        }
        questions.forEach(question -> imports.add(List.of(session("s-1", "First", question))));

        for (Object sessions : imports) {
            boolean documented = schema.validate(objectMapper.valueToTree(sessions)).isEmpty();
            HttpStatus status = post(json(sessions)).returnResult(String.class).getStatus();

            assertThat(status).as("%.300s", sessions).isEqualTo(documented ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
        }
    }

    @Test
    void import_when_a_correct_option_is_no_option_then_it_is_rejected_before_anything_is_stored() {
        assertRejected(List.of(session("s-1", "First", single("Q1")),
                        session("s-2", "Second", question("Q2", "SINGLE_PICK", List.of("typo")))),
                "$[1].questions[0]", "must appear in options");
    }

    @Test
    void import_when_the_file_repeats_an_id_a_name_or_a_question_then_it_is_rejected() {
        assertRejected(List.of(session("s-1", "First", single("Q1")), session("s-1", "Second", single("Q1"))),
                "$[1].sessionId", "unique");
        assertRejected(List.of(session("s-1", "First", single("Q1")), session("s-2", "First", single("Q1"))),
                "$[1].name", "unique");
        assertRejected(List.of(session("s-1", "First", single("Q1"), single("Q1"))),
                "$[0].questions[1]", "must not repeat");
    }

    @Test
    void import_when_the_body_is_no_list_of_sessions_then_it_is_rejected_without_echoing_it() {
        Map.of("[{ secret", "must be valid JSON", " ", "must be a list of sessions", "{}", "must be a list of sessions")
                .forEach((body, rule) -> post(body.getBytes(StandardCharsets.UTF_8)).expectStatus().isBadRequest()
                        .expectBody(SessionImportErrorDto.class)
                        .value(error -> assertThat(error.violations())
                                .containsExactly(new SessionImportViolation("$", rule))));
    }

    @Test
    void import_when_the_name_belongs_to_another_session_then_409_and_nothing_is_stored() {
        upload(session("s-1", "First", single("Q1"))).expectStatus().isOk();

        upload(session("s-3", "Third", single("Q3")), session("s-2", "First", single("Q2")))
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody(SessionImportErrorDto.class)
                .value(error -> assertThat(error.violations()).singleElement()
                        .extracting(SessionImportViolation::location).isEqualTo("$[1].name"));

        assertThat(quizSessionRepository.count()).isEqualTo(1);
        assertThat(questionRepository.count()).isEqualTo(1);
    }

    private void assertRejected(List<Map<String, Object>> sessions, String location, String rule) {
        post(json(sessions)).expectStatus().isBadRequest()
                .expectBody(SessionImportErrorDto.class)
                .value(error -> assertThat(error.violations())
                        .anySatisfy(violation -> {
                            assertThat(violation.location()).isEqualTo(location);
                            assertThat(violation.rule()).contains(rule);
                        }));
        assertThat(quizSessionRepository.count()).isZero();
        assertThat(questionRepository.count()).isZero();
    }

    @SafeVarargs
    private WebTestClient.ResponseSpec upload(Map<String, Object>... sessions) {
        return post(json(List.of(sessions)));
    }

    private WebTestClient.ResponseSpec post(byte[] content) {
        return webTestClient.post().uri("/session").contentType(MediaType.APPLICATION_JSON).bodyValue(content).exchange();
    }

    private byte[] json(Object content) {
        try {
            return objectMapper.writeValueAsBytes(content);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Long> questionIdsOf(String publicId) {
        return transactionTemplate.execute(status ->
                List.copyOf(quizSessionRepository.findByPublicId(publicId).orElseThrow().getQuestionIds()));
    }

    private List<String> titlesOf(String publicId) {
        return questionIdsOf(publicId).stream()
                .map(id -> questionRepository.findById(id).orElseThrow())
                .map(Question::getTitle)
                .toList();
    }

    @SafeVarargs
    private static Map<String, Object> session(String id, String name, Map<String, Object>... questions) {
        return Map.of("sessionId", id, "name", name, "questions", List.of(questions));
    }

    private static Map<String, Object> with(Map<String, Object> element, String property, Object value) {
        Map<String, Object> changed = new HashMap<>(element);
        changed.put(property, value);
        return changed;
    }

    private static Map<String, Object> without(Map<String, Object> element, String property) {
        Map<String, Object> changed = new HashMap<>(element);
        changed.remove(property);
        return changed;
    }

    private static Map<String, Object> single(String title) {
        return question(title, "SINGLE_PICK", List.of("a"));
    }

    private static Map<String, Object> decision(String title) {
        Map<String, Object> decision = new HashMap<>(question(title, "DECISION", List.of()));
        decision.put("positiveCategory", "yes");
        decision.put("negativeCategory", "no");
        return decision;
    }

    private static Map<String, Object> question(String title, String type, List<String> correctOptions) {
        return Map.of("title", title, "text", "Text", "type", type,
                "options", List.of("a", "b", "c"), "correctOptions", correctOptions);
    }
}
