package com.quizzler.api.session.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSessionRepository.SessionQuestionCount;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * The parts of the session list (REQ_7) that are decided in Java: the slice guards, the wire
 * mapping and how the question counts are fetched.
 *
 * The search and the order are deliberately <b>not</b> here. Both are a {@link Specification}
 * handed to the repository, so a mock never executes them — asserting on it would verify that
 * a predicate was passed, not that it matches anything. They are covered against a database in
 * {@code SessionCatalogControllerTests}.
 */
@ExtendWith(MockitoExtension.class)
class SessionCatalogServiceTests {

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @InjectMocks
    private SessionCatalogService sessionCatalogService;

    @Test
    void getSessions_maps_a_session_to_its_name_public_id_and_question_count() {
        expectSlice(List.of(session(1L, "isaqb-pool", "iSAQB Pool")), 1);
        expectQuestionCounts(questionCount(1L, 45));

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 20);

        assertThat(page.getContent())
                .extracting(SessionListItemDto::getPublicId,
                        SessionListItemDto::getName,
                        SessionListItemDto::getQuestionCount)
                .containsExactly(tuple("isaqb-pool", "iSAQB Pool", 45));
    }

    @Test
    void getSessions_keeps_the_name_of_a_nameless_session_absent() {
        expectSlice(List.of(session(1L, "isaqb-pool", null)), 1);
        expectQuestionCounts(questionCount(1L, 45));

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 20);

        // the label is derived by the client - the api transports what it is made of
        assertThat(page.getContent().get(0).getName()).isNull();
        assertThat(page.getContent().get(0).getPublicId()).isEqualTo("isaqb-pool");
    }

    @Test
    void getSessions_reports_the_figures_of_the_slice() {
        expectSlice(List.of(session(1L, "s-1", "Alpha"), session(2L, "s-2", "Beta")), 5);
        expectQuestionCounts(questionCount(1L, 3), questionCount(2L, 4));

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 2);

        assertThat(page.getPage()).isZero();
        assertThat(page.getSize()).isEqualTo(2);
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.isLast()).isFalse();
    }

    @Test
    void getSessions_fetches_the_question_counts_of_the_whole_slice_in_one_query() {
        expectSlice(List.of(session(1L, "s-1", "Alpha"), session(2L, "s-2", "Beta")), 2);
        expectQuestionCounts(questionCount(1L, 3), questionCount(2L, 4));

        sessionCatalogService.getSessions(null, 0, 20);

        // reading the lazy question ids per session would cost one select each
        ArgumentCaptor<List<Long>> sessionIds = ArgumentCaptor.forClass(List.class);
        Mockito.verify(quizSessionRepository).countQuestionsBySessionIds(sessionIds.capture());
        assertThat(sessionIds.getValue()).containsExactly(1L, 2L);
    }

    @Test
    void getSessions_when_a_session_reports_no_question_count_then_it_is_zero() {
        expectSlice(List.of(session(1L, "s-1", "Alpha")), 1);
        expectQuestionCounts();

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 20);

        assertThat(page.getContent().get(0).getQuestionCount()).isZero();
    }

    @Test
    void getSessions_when_the_slice_is_empty_then_no_count_query_is_issued() {
        expectSlice(List.of(), 0);

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 20);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.isLast()).isTrue();
        Mockito.verify(quizSessionRepository, Mockito.never()).countQuestionsBySessionIds(Mockito.anyList());
    }

    @Test
    void getSessions_asks_the_repository_for_the_requested_slice() {
        expectSlice(List.of(), 0);

        sessionCatalogService.getSessions(null, 3, 5);

        assertThat(requestedPageable().getPageNumber()).isEqualTo(3);
        assertThat(requestedPageable().getPageSize()).isEqualTo(5);
    }

    @Test
    void getSessions_caps_the_size_so_that_the_list_cannot_be_pulled_at_once() {
        expectSlice(List.of(), 0);

        SessionPageDto page = sessionCatalogService.getSessions(null, 0, 5000);

        assertThat(requestedPageable().getPageSize()).isEqualTo(SessionCatalogService.MAX_PAGE_SIZE);
        assertThat(page.getSize()).isEqualTo(SessionCatalogService.MAX_PAGE_SIZE);
    }

    @Test
    void getSession_returns_the_label_and_the_question_count_of_the_session() {
        Mockito.when(quizSessionRepository.findByPublicId("isaqb-pool"))
                .thenReturn(Optional.of(session(1L, "isaqb-pool", "iSAQB Pool")));
        expectQuestionCounts(questionCount(1L, 45));

        SessionListItemDto invitation = sessionCatalogService.getSession("isaqb-pool");

        assertThat(invitation.getPublicId()).isEqualTo("isaqb-pool");
        assertThat(invitation.getName()).isEqualTo("iSAQB Pool");
        assertThat(invitation.getQuestionCount()).isEqualTo(45);
    }

    @Test
    void getSession_when_the_session_has_no_questions_then_the_count_is_zero() {
        Mockito.when(quizSessionRepository.findByPublicId("leer"))
                .thenReturn(Optional.of(session(1L, "leer", "Leere Session")));
        expectQuestionCounts();

        // the invitation has to be able to warn about a session nobody could answer
        assertThat(sessionCatalogService.getSession("leer").getQuestionCount()).isZero();
    }

    @Test
    void getSession_when_the_session_does_not_exist_throws_404() {
        Mockito.when(quizSessionRepository.findByPublicId("gibtesnicht")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionCatalogService.getSession("gibtesnicht"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getSessions_when_the_page_is_negative_throws_400() {
        assertThatThrownBy(() -> sessionCatalogService.getSessions(null, -1, 20))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getSessions_when_the_size_is_not_positive_throws_400() {
        assertThatThrownBy(() -> sessionCatalogService.getSessions(null, 0, 0))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getSessions_when_the_request_is_invalid_then_nothing_is_read() {
        assertThatThrownBy(() -> sessionCatalogService.getSessions(null, -1, 20))
                .isInstanceOf(ResponseStatusException.class);

        Mockito.verifyNoInteractions(quizSessionRepository);
    }

    private void expectSlice(List<QuizSession> sessions, long totalElements) {
        Mockito.when(quizSessionRepository.findAll(Mockito.<Specification<QuizSession>>any(), Mockito.any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(
                        sessions, invocation.getArgument(1, Pageable.class), totalElements));
    }

    private void expectQuestionCounts(SessionQuestionCount... counts) {
        Mockito.when(quizSessionRepository.countQuestionsBySessionIds(Mockito.anyList()))
                .thenReturn(Arrays.stream(counts).collect(Collectors.toList()));
    }

    private Pageable requestedPageable() {
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        Mockito.verify(quizSessionRepository)
                .findAll(Mockito.<Specification<QuizSession>>any(), pageable.capture());
        return pageable.getValue();
    }

    private static QuizSession session(long id, String publicId, String name) {
        QuizSession session = new QuizSession(publicId, name, null);
        ReflectionTestUtils.setField(session, "id", id);
        return session;
    }

    private static SessionQuestionCount questionCount(long sessionId, int questionCount) {
        return new SessionQuestionCount() {

            @Override
            public Long getSessionId() {
                return sessionId;
            }

            @Override
            public int getQuestionCount() {
                return questionCount;
            }
        };
    }
}
