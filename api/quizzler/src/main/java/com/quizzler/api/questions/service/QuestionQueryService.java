package com.quizzler.api.questions.service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.quizzler.api.questions.api.OptionView;
import com.quizzler.api.questions.api.QuestionQueries;
import com.quizzler.api.questions.api.QuestionView;
import com.quizzler.api.questions.domain.DecisionQuestion;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Serves the published {@link QuestionQueries} of the questions context from its entities. */
@Service
public class QuestionQueryService implements QuestionQueries {

    private final QuestionRepository questionRepository;

    public QuestionQueryService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<QuestionView> findById(long questionId) {
        return questionRepository.findById(questionId).map(QuestionQueryService::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionView> findAllById(Collection<Long> questionIds) {
        return questionRepository.findAllById(questionIds).stream()
                .map(QuestionQueryService::toView)
                .collect(Collectors.toList());
    }

    private static QuestionView toView(Question question) {
        String positiveCategory = null;
        String negativeCategory = null;
        if (question instanceof DecisionQuestion) {
            DecisionQuestion decisionQuestion = (DecisionQuestion) question;
            positiveCategory = decisionQuestion.getPositiveCategory();
            negativeCategory = decisionQuestion.getNegativeCategory();
        }
        return new QuestionView(
                question.getId(),
                question.getType(),
                question.getTitle(),
                question.getText(),
                positiveCategory,
                negativeCategory,
                question.getOptions().stream()
                        .map(option -> new OptionView(option.getId(), option.getText(), option.isCorrect()))
                        .collect(Collectors.toList()));
    }
}
