package com.quizzler.api.session.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Predicate;
import javax.validation.Validator;

import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.question.InvalidQuestionDefinitionException;
import com.quizzler.api.session.domain.question.QuestionDefinition;
import com.quizzler.api.session.domain.question.QuestionRegistry;
import com.quizzler.api.session.dto.SessionImportDto;
import com.quizzler.api.session.dto.SessionImportViolation;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.dto.SessionPageSearchParameter;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSessionRepository.SessionQuestionCount;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SessionCatalogService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private static final char ESCAPE = '\\';

    private final QuizSessionRepository quizSessionRepository;
    private final QuestionRegistry questionRegistry;
    private final TransactionTemplate transactionTemplate;
    private final Validator validator;

    public SessionCatalogService(QuizSessionRepository quizSessionRepository,
                                 QuestionRegistry questionRegistry,
                                 TransactionTemplate transactionTemplate,
                                 Validator validator) {
        this.quizSessionRepository = quizSessionRepository;
        this.questionRegistry = questionRegistry;
        this.transactionTemplate = transactionTemplate;
        this.validator = validator;
    }

    /**
     * Creates the given sessions together with their questions, or replaces those that already
     * exist (REQ_11).
     *
     * Deliberately not {@code @Transactional}: no transaction may span the questions and the
     * session context. Everything is validated before the first write, and a session is written
     * after its questions, so an interruption never leaves an incomplete session behind.
     * Repeating the import completes it.
     *
     * @throws InvalidSessionImportException   if a session or one of its questions violates a rule
     * @throws SessionNameAlreadyUsedException if a name belongs to a session with another id
     */
    public List<SessionListItemDto> importSessions(List<SessionImportDto> sessions) {
        requireValid(sessions);
        requireNamesUnused(sessions);

        return sessions.stream().map(session -> importSession(session, sessions)).toList();
    }

    private SessionListItemDto importSession(SessionImportDto session, List<SessionImportDto> allSessions) {
        List<Long> questionIds = questionRegistry.register(definitionsOf(session));
        try {
            createOrReplace(session, questionIds);
        } catch (DataIntegrityViolationException e) {
            // a concurrent import has taken the name, or created the same session
            requireNamesUnused(allSessions);
            createOrReplace(session, questionIds);
        }
        return new SessionListItemDto(session.sessionId(), session.name(), questionIds.size());
    }

    private void createOrReplace(SessionImportDto session, List<Long> questionIds) {
        transactionTemplate.executeWithoutResult(status ->
                quizSessionRepository.findByPublicId(session.sessionId()).ifPresentOrElse(
                        existing -> existing.replaceWith(session.name(), questionIds),
                        () -> quizSessionRepository.save(
                                new QuizSession(session.sessionId(), session.name(), questionIds))));
    }

    private void requireValid(List<SessionImportDto> sessions) {
        List<SessionImportViolation> violations = new ArrayList<>();
        if (sessions.isEmpty()) {
            violations.add(new SessionImportViolation("$", "must contain at least one session"));
        }
        Set<String> sessionIds = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (int index = 0; index < sessions.size(); index++) {
            SessionImportDto session = sessions.get(index);
            String location = locationOf(index);
            List<SessionImportViolation> constraintViolations = constraintViolationsOf(session, location);
            if (!constraintViolations.isEmpty()) {
                // the rules below rely on complete sessions
                violations.addAll(constraintViolations);
                continue;
            }
            if (!sessionIds.add(session.sessionId())) {
                violations.add(new SessionImportViolation(location + ".sessionId", "must be unique within the import"));
            }
            if (!names.add(session.name())) {
                violations.add(new SessionImportViolation(location + ".name", "must be unique within the import"));
            }
            violations.addAll(violationsOf(definitionsOf(session), location));
        }
        if (!violations.isEmpty()) {
            throw new InvalidSessionImportException(violations);
        }
    }

    private List<SessionImportViolation> constraintViolationsOf(SessionImportDto session, String location) {
        if (session == null) {
            return List.of(new SessionImportViolation(location, "must not be null"));
        }
        return validator.validate(session).stream()
                .map(violation -> new SessionImportViolation(
                        // the validator appends this to the path of an element of a list of strings
                        location + "." + violation.getPropertyPath().toString().replace(".<list element>", ""),
                        violation.getMessage()))
                .sorted(Comparator.comparing(SessionImportViolation::location))
                .toList();
    }

    private List<SessionImportViolation> violationsOf(List<QuestionDefinition> definitions, String sessionLocation) {
        List<SessionImportViolation> violations = new ArrayList<>();
        Set<QuestionDefinition> distinct = new HashSet<>();
        for (int index = 0; index < definitions.size(); index++) {
            QuestionDefinition definition = definitions.get(index);
            String location = sessionLocation + ".questions[" + index + "]";
            if (!distinct.add(definition)) {
                violations.add(new SessionImportViolation(location, "must not repeat a question of the same session"));
            }
            try {
                questionRegistry.validate(definition);
            } catch (InvalidQuestionDefinitionException e) {
                violations.add(new SessionImportViolation(location, e.getMessage()));
            }
        }
        return violations;
    }

    private void requireNamesUnused(List<SessionImportDto> sessions) {
        List<SessionImportViolation> violations = new ArrayList<>();
        for (int index = 0; index < sessions.size(); index++) {
            SessionImportDto session = sessions.get(index);
            if (quizSessionRepository.existsByNameAndPublicIdNot(session.name(), session.sessionId())) {
                violations.add(new SessionImportViolation(
                        locationOf(index) + ".name", "is already used by a session with a different sessionId"));
            }
        }
        if (!violations.isEmpty()) {
            throw new SessionNameAlreadyUsedException(violations);
        }
    }

    private static String locationOf(int sessionIndex) {
        return "$[" + sessionIndex + "]";
    }

    private static List<QuestionDefinition> definitionsOf(SessionImportDto session) {
        return session.questions().stream()
                .map(question -> new QuestionDefinition(
                        question.type(),
                        question.title(),
                        question.text(),
                        question.positiveCategory(),
                        question.negativeCategory(),
                        question.options(),
                        new HashSet<>(question.correctOptions())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SessionPageDto getSessions(SessionPageSearchParameter parameter) {
       
        int effectiveSize = Math.min(parameter.size(), MAX_PAGE_SIZE);

        Page<QuizSession> slice = quizSessionRepository.findAll(
                matching(wordsOf(parameter.searchString())), PageRequest.of(parameter.page(), effectiveSize));
        Map<Long, Integer> questionCounts = questionCountsOf(slice.getContent());

        return new SessionPageDto(
                parameter.page(),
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
                .orElseThrow(() -> new SessionNotFoundException(publicId));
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
            Expression<String> name = root.get("name");
            Expression<String> publicId = root.get("publicId");

            if (!isCountQuery(query.getResultType())) {
                // names may still differ in case only; the unique public id makes the order total
                query.orderBy(
                        builder.asc(builder.lower(name)),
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
