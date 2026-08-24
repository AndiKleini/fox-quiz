package com.quizzler.api.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Predicate;

import com.quizzler.api.domain.QuizSession;
import com.quizzler.api.dto.SessionListItemDto;
import com.quizzler.api.dto.SessionPageDto;
import com.quizzler.api.repository.QuizSessionRepository;
import com.quizzler.api.repository.QuizSessionRepository.SessionQuestionCount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * The list of all sessions for the trainer (REQ_7) — the page from which a session's
 * statistics are reached.
 *
 * Read-only: finding a session never changes one. Two rules of the requirement are
 * implemented here rather than left to the caller:
 * <ul>
 *   <li>the list is ordered by <b>label</b> — the name, or the public id when there is none —
 *       and completed by the public id. Labels are not unique, so ordering by label alone is
 *       no total order and an incrementally loaded list would show one session twice and skip
 *       another;</li>
 *   <li>the search term is split into words that all have to match, each anywhere in the name
 *       or in the public id, irrespective of case. Filtering happens in the query, so that a
 *       match is found regardless of how far the trainer has scrolled.</li>
 * </ul>
 */
@Service
public class SessionCatalogService {

    /** Slice size used when the client does not ask for one. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** Upper bound of a slice, so that the list cannot be pulled in one request. */
    public static final int MAX_PAGE_SIZE = 100;

    private static final char ESCAPE = '\\';

    private final QuizSessionRepository quizSessionRepository;

    public SessionCatalogService(QuizSessionRepository quizSessionRepository) {
        this.quizSessionRepository = quizSessionRepository;
    }

    /**
     * One slice of the session list. A slice beyond the end of the list is empty rather than
     * an error, and a term matching nothing yields an empty slice with a total of zero — both
     * are states the page displays, not failures.
     */
    @Transactional(readOnly = true)
    public SessionPageDto getSessions(String search, int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must not be negative");
        }
        if (size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be at least 1");
        }
        int effectiveSize = Math.min(size, MAX_PAGE_SIZE);

        Page<QuizSession> slice = quizSessionRepository.findAll(
                matching(wordsOf(search)), PageRequest.of(page, effectiveSize));
        Map<Long, Integer> questionCounts = questionCountsOf(slice.getContent());

        return new SessionPageDto(
                page,
                effectiveSize,
                (int) slice.getTotalElements(),
                slice.isLast(),
                slice.getContent().stream()
                        .map(session -> new SessionListItemDto(
                                session.getPublicId(),
                                session.getName(),
                                questionCounts.getOrDefault(session.getId(), 0)))
                        .collect(Collectors.toList()));
    }

    /**
     * The one session a trainer is about to publish (REQ_9): its label and how many questions
     * it holds. A session that does not exist is a 404 rather than an empty invitation.
     */
    @Transactional(readOnly = true)
    public SessionListItemDto getSession(String publicId) {
        QuizSession session = quizSessionRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Session " + publicId + " not found"));
        return new SessionListItemDto(
                session.getPublicId(),
                session.getName(),
                questionCountsOf(List.of(session)).getOrDefault(session.getId(), 0));
    }

    /**
     * The words of a search term. Surrounding and repeated whitespace is not significant, so
     * a term of only whitespace is an empty term and matches every session.
     */
    private static List<String> wordsOf(String search) {
        if (search == null || search.isBlank()) {
            return List.of();
        }
        return Arrays.stream(search.trim().split("\\s+"))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Sessions whose name or public id contains every word of the term, and the order of the
     * list. The order is attached here because it is a property of the list itself, not of the
     * request — it holds whether or not a term was given.
     */
    private static Specification<QuizSession> matching(List<String> words) {
        return (root, query, builder) -> {
            Expression<String> name = builder.coalesce(root.get("name"), "");
            Expression<String> publicId = root.get("publicId");

            if (!isCountQuery(query.getResultType())) {
                // the label decides the order; the unique public id makes it a total one
                query.orderBy(
                        builder.asc(builder.lower(builder.<String>coalesce(root.get("name"), publicId))),
                        builder.asc(publicId));
            }

            List<Predicate> perWord = new ArrayList<>();
            for (String word : words) {
                String pattern = "%" + escaped(word.toLowerCase(Locale.ROOT)) + "%";
                perWord.add(builder.or(
                        builder.like(builder.lower(name), pattern, ESCAPE),
                        builder.like(builder.lower(publicId), pattern, ESCAPE)));
            }
            return perWord.isEmpty() ? builder.conjunction() : builder.and(perWord.toArray(new Predicate[0]));
        };
    }

    /**
     * The same specification serves the count query behind the total, and a count query must
     * carry no ordering — ordering it is rejected by the database and is meaningless anyway.
     */
    private static boolean isCountQuery(Class<?> resultType) {
        return Long.class.equals(resultType) || long.class.equals(resultType);
    }

    /** A search term is matched literally: its wildcards are text, not pattern syntax. */
    private static String escaped(String word) {
        StringBuilder escaped = new StringBuilder(word.length());
        for (char character : word.toCharArray()) {
            if (character == '%' || character == '_' || character == ESCAPE) {
                escaped.append(ESCAPE);
            }
            escaped.append(character);
        }
        return escaped.toString();
    }

    /** Question counts of a whole slice in one query — see the repository for why. */
    private Map<Long, Integer> questionCountsOf(List<QuizSession> sessions) {
        if (sessions.isEmpty()) {
            return Map.of();
        }
        List<Long> sessionIds = sessions.stream().map(QuizSession::getId).collect(Collectors.toList());
        return quizSessionRepository.countQuestionsBySessionIds(sessionIds).stream()
                .collect(Collectors.toMap(
                        SessionQuestionCount::getSessionId,
                        SessionQuestionCount::getQuestionCount,
                        (first, second) -> first,
                        LinkedHashMap::new));
    }
}
