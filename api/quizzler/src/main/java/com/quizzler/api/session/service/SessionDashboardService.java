package com.quizzler.api.session.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.quizzler.api.session.domain.Answer;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.SessionQuestion;
import com.quizzler.api.session.domain.question.Solution;
import com.quizzler.api.session.dto.DashboardOptionDto;
import com.quizzler.api.session.dto.DashboardQuestionDto;
import com.quizzler.api.session.dto.DashboardQuestionPageDto;
import com.quizzler.api.session.dto.SessionDashboardDto;
import com.quizzler.api.session.repository.AnswerRepository;
import com.quizzler.api.session.repository.AnswerRepository.AnsweredQuestion;
import com.quizzler.api.session.repository.QuizAttemptRepository;
import com.quizzler.api.session.repository.QuizSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SessionDashboardService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private final QuizSessionRepository quizSessionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;
    private final QuestionLookup questionLookup;

    public SessionDashboardService(QuizSessionRepository quizSessionRepository,
                                   QuizAttemptRepository quizAttemptRepository,
                                   AnswerRepository answerRepository,
                                   QuestionLookup questionLookup) {
        this.quizSessionRepository = quizSessionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.questionLookup = questionLookup;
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

    private List<DashboardQuestionDto> toQuestionStatistics(QuizSession session,
                                                            List<Long> pageQuestionIds,
                                                            int firstPosition) {
        if (pageQuestionIds.isEmpty()) {
            return List.of();
        }
        Map<Long, SessionQuestion> questionsById = questionLookup.findQuestions(pageQuestionIds);
        Map<Long, List<Answer>> answersByQuestion =
                answerRepository.findByAttemptSessionAndQuestionIdIn(session, pageQuestionIds).stream()
                        .collect(Collectors.groupingBy(Answer::getQuestionId));

        List<DashboardQuestionDto> statistics = new ArrayList<>();
        for (int index = 0; index < pageQuestionIds.size(); index++) {
            SessionQuestion question = questionsById.get(pageQuestionIds.get(index));
            if (question == null) {
                continue;
            }
            List<Answer> answers = answersByQuestion.getOrDefault(question.questionId(), List.of());
            statistics.add(toStatistics(question, firstPosition + index, countedAnswers(answers)));
        }
        return statistics;
    }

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

    private DashboardQuestionDto toStatistics(SessionQuestion question, int position, Collection<Answer> answers) {
        Solution solution = question.solution();
        Map<Long, Integer> picksPerOption = new HashMap<>();
        int correctCount = 0;
        for (Answer answer : answers) {
            if (solution.isSolvedBy(answer.getSelectedOptionIds())) {
                correctCount++;
            }
            answer.getSelectedOptionIds().forEach(optionId -> picksPerOption.merge(optionId, 1, Integer::sum));
        }

        List<DashboardOptionDto> options = question.options().stream()
                .map(option -> new DashboardOptionDto(
                        option.optionId(),
                        option.text(),
                        option.partOfSolution(),
                        picksPerOption.getOrDefault(option.optionId(), 0)))
                .collect(Collectors.toList());

        return new DashboardQuestionDto(
                question.questionId(),
                position,
                question.title(),
                question.text(),
                question.kind(),
                answers.size(),
                correctCount,
                answers.size() - correctCount,
                question.positiveCategory(),
                question.negativeCategory(),
                options);
    }

    private QuizSession requireSession(String sessionPublicId) {
        return quizSessionRepository.findByPublicId(sessionPublicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Session " + sessionPublicId + " not found"));
    }
}
