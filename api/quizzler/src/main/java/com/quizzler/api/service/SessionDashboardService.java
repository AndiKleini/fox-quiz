package com.quizzler.api.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.quizzler.api.domain.Answer;
import com.quizzler.api.domain.DecisionQuestion;
import com.quizzler.api.domain.Question;
import com.quizzler.api.domain.QuizSession;
import com.quizzler.api.dto.DashboardOptionDto;
import com.quizzler.api.dto.DashboardQuestionDto;
import com.quizzler.api.dto.DashboardQuestionPageDto;
import com.quizzler.api.dto.SessionDashboardDto;
import com.quizzler.api.repository.AnswerRepository;
import com.quizzler.api.repository.AnswerRepository.AnsweredQuestion;
import com.quizzler.api.repository.QuestionRepository;
import com.quizzler.api.repository.QuizAttemptRepository;
import com.quizzler.api.repository.QuizSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Statistics of a conducted session for the trainer dashboard (REQ_5).
 *
 * Every method is read-only: the dashboard never changes a session, an attempt or an answer.
 * A session without any attempt is not an error — its figures are simply zero.
 *
 * The counting rules live here rather than in the queries, so that they stay readable and
 * stay the single place REQ_6's question detail can reuse them:
 * <ul>
 *   <li>the denominator of a question is the number of answers submitted <b>for it</b>, not
 *       the number of attempts of the session;</li>
 *   <li>at most one answer per attempt and question is counted, the most recent one;</li>
 *   <li>an answer is correct exactly when its selection equals the question's set of correct
 *       options — all-or-nothing, a partially correct answer counts as incorrect.</li>
 * </ul>
 */
@Service
public class SessionDashboardService {

    /** Slice size used when the client does not ask for one. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** Upper bound of a slice, so that the list cannot be pulled in one request. */
    public static final int MAX_PAGE_SIZE = 100;

    private final QuizSessionRepository quizSessionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;
    private final QuestionRepository questionRepository;

    public SessionDashboardService(QuizSessionRepository quizSessionRepository,
                                   QuizAttemptRepository quizAttemptRepository,
                                   AnswerRepository answerRepository,
                                   QuestionRepository questionRepository) {
        this.quizSessionRepository = quizSessionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional(readOnly = true)
    public SessionDashboardDto getDashboard(String sessionPublicId) {
        QuizSession session = requireSession(sessionPublicId);
        List<Long> questionIds = session.getSpecification().getQuestionIds();

        return new SessionDashboardDto(
                session.getPublicId(),
                quizAttemptRepository.countBySession(session),
                countFinishedAttempts(session, questionIds),
                questionIds.size());
    }

    /**
     * One slice of the question list, in the order defined by the session's specification.
     * A page beyond the end of the list is empty rather than an error, so that the endless
     * scrolling can simply stop.
     */
    @Transactional(readOnly = true)
    public DashboardQuestionPageDto getQuestions(String sessionPublicId, int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must not be negative");
        }
        if (size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be at least 1");
        }
        int effectiveSize = Math.min(size, MAX_PAGE_SIZE);

        QuizSession session = requireSession(sessionPublicId);
        List<Long> questionIds = session.getSpecification().getQuestionIds();
        int fromIndex = (int) Math.min((long) page * effectiveSize, questionIds.size());
        int toIndex = Math.min(fromIndex + effectiveSize, questionIds.size());
        List<Long> pageQuestionIds = questionIds.subList(fromIndex, toIndex);

        return new DashboardQuestionPageDto(
                page,
                effectiveSize,
                questionIds.size(),
                toIndex >= questionIds.size(),
                toQuestionStatistics(session, pageQuestionIds, fromIndex));
    }

    /**
     * Attempts in which every question of the specification has been answered. A specification
     * without questions has no finished attempts — not every attempt.
     */
    private long countFinishedAttempts(QuizSession session, List<Long> questionIds) {
        if (questionIds.isEmpty()) {
            return 0;
        }
        return answerRepository.findAnsweredQuestionsBySession(session).stream()
                .collect(Collectors.groupingBy(
                        AnsweredQuestion::getAttemptId,
                        Collectors.mapping(AnsweredQuestion::getQuestionId, Collectors.toSet())))
                .values().stream()
                .filter(answeredQuestionIds -> answeredQuestionIds.containsAll(questionIds))
                .count();
    }

    /**
     * Resolves the questions of the slice and enriches them with their figures, keeping the
     * order of the specification. Ids without a question are left out of the content, as in
     * {@code QuizAttemptService}; the total stays the size of the specification.
     */
    private List<DashboardQuestionDto> toQuestionStatistics(QuizSession session,
                                                            List<Long> pageQuestionIds,
                                                            int firstPosition) {
        if (pageQuestionIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Question> questionsById = questionRepository.findAllById(pageQuestionIds).stream()
                .collect(Collectors.toMap(Question::getId, question -> question));
        Map<Long, List<Answer>> answersByQuestion =
                answerRepository.findByAttemptSessionAndQuestionIdIn(session, pageQuestionIds).stream()
                        .collect(Collectors.groupingBy(Answer::getQuestionId));

        List<DashboardQuestionDto> statistics = new ArrayList<>();
        for (int index = 0; index < pageQuestionIds.size(); index++) {
            Question question = questionsById.get(pageQuestionIds.get(index));
            if (question == null) {
                continue;
            }
            List<Answer> answers = answersByQuestion.getOrDefault(question.getId(), List.of());
            statistics.add(toStatistics(question, firstPosition + index, countedAnswers(answers)));
        }
        return statistics;
    }

    /**
     * Reduces the answers of one question to the counted ones: the most recent answer per
     * attempt. Equal submission timestamps are decided by the answer id, so that the outcome
     * does not depend on the order the rows are read in.
     */
    private Collection<Answer> countedAnswers(List<Answer> answers) {
        Map<Long, Answer> latestPerAttempt = new LinkedHashMap<>();
        for (Answer answer : answers) {
            latestPerAttempt.merge(answer.getAttempt().getId(), answer, SessionDashboardService::moreRecent);
        }
        return latestPerAttempt.values();
    }

    private static Answer moreRecent(Answer current, Answer candidate) {
        int bySubmission = candidate.getSubmittedAt().compareTo(current.getSubmittedAt());
        if (bySubmission != 0) {
            return bySubmission > 0 ? candidate : current;
        }
        if (candidate.getId() == null || current.getId() == null) {
            return current;
        }
        return candidate.getId() > current.getId() ? candidate : current;
    }

    private DashboardQuestionDto toStatistics(Question question, int position, Collection<Answer> answers) {
        Set<Long> correctOptionIds = new HashSet<>(question.getCorrectOptionIds());
        Map<Long, Integer> picksPerOption = new HashMap<>();
        int correctCount = 0;
        for (Answer answer : answers) {
            Set<Long> selectedOptionIds = new HashSet<>(answer.getSelectedOptionIds());
            if (selectedOptionIds.equals(correctOptionIds)) {
                correctCount++;
            }
            selectedOptionIds.forEach(optionId -> picksPerOption.merge(optionId, 1, Integer::sum));
        }

        List<DashboardOptionDto> options = question.getOptions().stream()
                .map(option -> new DashboardOptionDto(
                        option.getId(),
                        option.getText(),
                        option.isCorrect(),
                        picksPerOption.getOrDefault(option.getId(), 0)))
                .collect(Collectors.toList());

        return new DashboardQuestionDto(
                question.getId(),
                position,
                question.getTitle(),
                question.getText(),
                question.getType(),
                answers.size(),
                correctCount,
                answers.size() - correctCount,
                question instanceof DecisionQuestion ? ((DecisionQuestion) question).getPositiveCategory() : null,
                question instanceof DecisionQuestion ? ((DecisionQuestion) question).getNegativeCategory() : null,
                options);
    }

    private QuizSession requireSession(String sessionPublicId) {
        return quizSessionRepository.findByPublicId(sessionPublicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Session " + sessionPublicId + " not found"));
    }
}
