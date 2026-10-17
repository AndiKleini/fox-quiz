package com.quizzler.api.session.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSpecificationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * The session list of REQ_7 end to end. The order and the search semantics are expressed as
 * database queries, so they are verified against a database rather than against a mock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class SessionCatalogControllerTests {

    private static final String SESSIONS_URI = "/session";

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

    @Autowired
    private WebTestClient webTestClient;

    @BeforeEach
    void clearDatabase() {
        answerRepository.deleteAll();
        quizAttemptRepository.deleteAll();
        quizSessionRepository.deleteAll();
        quizSpecificationRepository.deleteAll();
        questionRepository.deleteAll();
    }

    @Test
    void getSessions_lists_every_session_with_its_name_public_id_and_question_count() {
        session("isaqb-pool", "iSAQB Pool", 3);

        assertThat(sessions(page(SESSIONS_URI)))
                .extracting(SessionListItemDto::getPublicId,
                        SessionListItemDto::getName,
                        SessionListItemDto::getQuestionCount)
                .containsExactly(tuple("isaqb-pool", "iSAQB Pool", 3));
    }

    @Test
    void getSessions_orders_by_label_irrespective_of_case() {
        session("s-1", "workshop teil 2", 1);
        session("s-2", "Architektur", 1);
        session("s-3", "iSAQB Pool", 1);

        assertThat(names(page(SESSIONS_URI)))
                .containsExactly("Architektur", "iSAQB Pool", "workshop teil 2");
    }

    @Test
    void getSessions_orders_a_session_without_a_name_by_its_public_id() {
        session("s-1", "Zulu", 1);
        session("beta-session", null, 1);
        session("s-2", "Alpha", 1);

        // the label of a nameless session is its public id, so it sorts between the two names
        assertThat(labels(page(SESSIONS_URI)))
                .containsExactly("Alpha", "beta-session", "Zulu");
    }

    @Test
    void getSessions_orders_sessions_of_equal_label_by_their_public_id() {
        session("s-2", "Doppelt", 1);
        session("s-1", "Doppelt", 1);
        session("s-3", "Doppelt", 1);

        // without the tie-break an incrementally loaded list could repeat one and skip another
        assertThat(publicIds(page(SESSIONS_URI))).containsExactly("s-1", "s-2", "s-3");
    }

    @Test
    void getSessions_returns_the_asked_for_slice_and_marks_the_end_of_the_list() {
        session("s-1", "Alpha", 1);
        session("s-2", "Beta", 1);
        session("s-3", "Gamma", 1);

        SessionPageDto first = page(SESSIONS_URI + "?page=0&size=2");
        assertThat(first.getPage()).isZero();
        assertThat(first.getSize()).isEqualTo(2);
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.isLast()).isFalse();
        assertThat(names(first)).containsExactly("Alpha", "Beta");

        SessionPageDto second = page(SESSIONS_URI + "?page=1&size=2");
        assertThat(second.isLast()).isTrue();
        assertThat(names(second)).containsExactly("Gamma");
    }

    @Test
    void getSessions_beyond_the_end_of_the_list_returns_an_empty_last_slice() {
        session("s-1", "Alpha", 1);

        SessionPageDto page = page(SESSIONS_URI + "?page=7&size=20");

        assertThat(page.getContent()).isEmpty();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void getSessions_without_any_session_returns_an_empty_last_slice() {
        SessionPageDto page = page(SESSIONS_URI);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void search_matches_any_part_of_the_name_irrespective_of_case() {
        session("s-1", "iSAQB Pool", 1);
        session("s-2", "Workshop Teil 1", 1);

        // the middle of the name, in the wrong case
        assertThat(names(search("saqb"))).containsExactly("iSAQB Pool");
    }

    @Test
    void search_matches_the_public_id_of_a_session_without_a_name() {
        session("isaqb-pool", null, 1);
        session("s-2", "Workshop", 1);

        assertThat(publicIds(search("isaqb"))).containsExactly("isaqb-pool");
    }

    @Test
    void search_matches_the_public_id_of_a_named_session() {
        session("isaqb-pool", "Fragensammlung", 1);

        assertThat(names(search("pool"))).containsExactly("Fragensammlung");
    }

    @Test
    void search_with_several_words_matches_all_of_them_in_any_order() {
        session("s-1", "Workshop Teil 1", 1);
        session("s-2", "Workshop Teil 2", 1);
        session("s-3", "Architektur Grundlagen", 1);

        assertThat(names(search("2 workshop"))).containsExactly("Workshop Teil 2");
    }

    @Test
    void search_ignores_surrounding_and_repeated_whitespace() {
        session("s-1", "Workshop Teil 1", 1);
        session("s-2", "Architektur", 1);

        assertThat(names(search("  workshop   teil  "))).containsExactly("Workshop Teil 1");
    }

    @Test
    void search_of_only_whitespace_is_an_empty_term_and_yields_the_full_list() {
        session("s-1", "Alpha", 1);
        session("s-2", "Beta", 1);

        assertThat(names(search("   "))).containsExactly("Alpha", "Beta");
    }

    @Test
    void search_matching_nothing_yields_an_empty_slice_with_a_total_of_zero() {
        session("s-1", "Alpha", 1);

        SessionPageDto page = search("nonexisting");

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.isLast()).isTrue();
    }

    @Test
    void search_treats_a_wildcard_in_the_term_as_text() {
        session("s-1", "Alpha", 1);
        session("s-2", "100% Architektur", 1);

        // '%' is what the trainer typed, not pattern syntax - it must not match everything
        assertThat(names(search("100%"))).containsExactly("100% Architektur");
    }

    @Test
    void search_figures_refer_to_the_matching_sessions_not_to_all_of_them() {
        session("s-1", "Workshop Teil 1", 1);
        session("s-2", "Workshop Teil 2", 1);
        session("s-3", "Architektur", 1);

        SessionPageDto page = search("workshop", 0, 1);

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.isLast()).isFalse();
        assertThat(names(page)).containsExactly("Workshop Teil 1");
    }

    @Test
    void getInvitation_returns_the_label_and_the_question_count_of_the_session() {
        session("isaqb-pool", "iSAQB Pool", 3);

        webTestClient.get().uri("/session/{publicId}/invitation", "isaqb-pool").exchange()
                .expectStatus().isOk()
                .expectBody(SessionListItemDto.class)
                .value(invitation -> {
                    assertThat(invitation.getPublicId()).isEqualTo("isaqb-pool");
                    assertThat(invitation.getName()).isEqualTo("iSAQB Pool");
                    assertThat(invitation.getQuestionCount()).isEqualTo(3);
                });
    }

    @Test
    void getInvitation_of_a_session_without_a_name_carries_no_name() {
        session("isaqb-pool", null, 1);

        webTestClient.get().uri("/session/{publicId}/invitation", "isaqb-pool").exchange()
                .expectStatus().isOk()
                .expectBody(SessionListItemDto.class)
                .value(invitation -> assertThat(invitation.getName()).isNull());
    }

    @Test
    void getInvitation_of_an_unknown_session_is_not_found() {
        webTestClient.get().uri("/session/{publicId}/invitation", "nonexisting").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void getInvitation_of_an_unknown_session_does_not_echo_the_public_id_in_the_response() {
        webTestClient.get().uri("/session/{publicId}/invitation", "nonexisting").exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectBody(String.class).isEqualTo("Session not found");
    }

    @Test
    void getInvitation_does_not_collide_with_the_quizzer_session_endpoint() {
        // NOte: The necessity of this test will disappear once the session catalogue and
        // the sessions are modelled as separate entities
        session("isaqb-pool", "iSAQB Pool", 1);

        // GET /session/{publicId} stays the quizzer's and keeps its own payload
        webTestClient.get().uri("/session/{publicId}", "isaqb-pool").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.publicId").isEqualTo("isaqb-pool")
                .jsonPath("$.name").doesNotExist();
    }

    @Test
    void getSessions_when_the_page_is_negative_then_it_is_rejected() {
        webTestClient.get().uri(SESSIONS_URI + "?page=-1").exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getSessions_when_the_page_is_not_a_number_then_the_error_does_not_echo_the_request_path() {
        webTestClient.get().uri(SESSIONS_URI + "?page=abc").exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.path").doesNotExist();
    }

    @Test
    void getSessions_when_the_size_is_not_positive_then_it_is_rejected() {
        webTestClient.get().uri(SESSIONS_URI + "?size=0").exchange()
                .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getSessions_caps_an_excessive_size_so_that_the_list_cannot_be_pulled_at_once() {
        session("s-1", "Alpha", 1);

        assertThat(page(SESSIONS_URI + "?size=5000").getSize()).isEqualTo(100);
    }

    /** A request carrying a search term — built through the URI builder so that the term is encoded once. */
    private SessionPageDto search(String term) {
        return search(term, null, null);
    }

    private SessionPageDto search(String term, Integer pageIndex, Integer size) {
        return webTestClient.get()
                .uri(builder -> {
                    builder.path(SESSIONS_URI).queryParam("search", term);
                    if (pageIndex != null) {
                        builder.queryParam("page", pageIndex);
                    }
                    if (size != null) {
                        builder.queryParam("size", size);
                    }
                    return builder.build();
                })
                .exchange()
                .expectStatus().isOk()
                .expectBody(SessionPageDto.class)
                .returnResult()
                .getResponseBody();
    }

    private SessionPageDto page(String uri) {
        return webTestClient.get().uri(uri).exchange()
                .expectStatus().isOk()
                .expectBody(SessionPageDto.class)
                .returnResult()
                .getResponseBody();
    }

    private static List<SessionListItemDto> sessions(SessionPageDto page) {
        return page.getContent();
    }

    private static List<String> names(SessionPageDto page) {
        return page.getContent().stream().map(SessionListItemDto::getName).collect(java.util.stream.Collectors.toList());
    }

    private static List<String> publicIds(SessionPageDto page) {
        return page.getContent().stream().map(SessionListItemDto::getPublicId).collect(java.util.stream.Collectors.toList());
    }

    /** What the page displays for a session: its name, or its public id when it has none. */
    private static List<String> labels(SessionPageDto page) {
        return page.getContent().stream()
                .map(session -> session.getName() == null ? session.getPublicId() : session.getName())
                .collect(java.util.stream.Collectors.toList());
    }

    private void session(String publicId, String name, int questionCount) {
        List<Long> questionIds = new java.util.ArrayList<>();
        for (int index = 0; index < questionCount; index++) {
            questionIds.add(questionRepository.save(
                    new SinglePickQuestion("Question " + publicId + " " + index, "Text")).getId());
        }
        QuizSpecification specification = quizSpecificationRepository.save(new QuizSpecification(questionIds));
        quizSessionRepository.save(new QuizSession(publicId, name, specification));
    }
}
