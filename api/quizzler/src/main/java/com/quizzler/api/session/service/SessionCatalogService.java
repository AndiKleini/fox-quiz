package com.quizzler.api.session.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Predicate;

import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSessionRepository.SessionQuestionCount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SessionCatalogService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private static final char ESCAPE = '\\';

    private final QuizSessionRepository quizSessionRepository;

    public SessionCatalogService(QuizSessionRepository quizSessionRepository) {
        this.quizSessionRepository = quizSessionRepository;
    }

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

    private static List<String> wordsOf(String search) {
        if (search == null || search.isBlank()) {
            return List.of();
        }
        return Arrays.stream(search.trim().split("\\s+"))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toList());
    }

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

    private static boolean isCountQuery(Class<?> resultType) {
        return Long.class.equals(resultType) || long.class.equals(resultType);
    }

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
