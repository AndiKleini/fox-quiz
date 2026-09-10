package com.quizzler.api.session.acl;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.quizzler.api.questions.api.OptionView;
import com.quizzler.api.questions.api.QuestionQueries;
import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.api.QuestionView;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.SessionOption;
import com.quizzler.api.session.domain.question.SessionQuestion;
import com.quizzler.api.session.domain.question.Solution;
import org.springframework.stereotype.Component;

@Component
class QuestionsTranslator implements QuestionLookup {

    private final QuestionQueries questionQueries;

    QuestionsTranslator(QuestionQueries questionQueries) {
        this.questionQueries = questionQueries;
    }

    @Override
    public Optional<Solution> findSolution(long questionId) {
        return questionQueries.findById(questionId)
                .map(QuestionsTranslator::toSessionQuestion)
                .map(SessionQuestion::solution);
    }

    @Override
    public Map<Long, QuestionKind> findKinds(Collection<Long> questionIds) {
        return questionQueries.findAllById(questionIds).stream()
                .collect(Collectors.toMap(QuestionView::id, view -> toKind(view.type())));
    }

    @Override
    public Map<Long, SessionQuestion> findQuestions(Collection<Long> questionIds) {
        return questionQueries.findAllById(questionIds).stream()
                .map(QuestionsTranslator::toSessionQuestion)
                .collect(Collectors.toMap(SessionQuestion::questionId, Function.identity()));
    }

    private static SessionQuestion toSessionQuestion(QuestionView view) {
        return new SessionQuestion(
                view.id(),
                toKind(view.type()),
                view.title(),
                view.text(),
                view.positiveCategory(),
                view.negativeCategory(),
                view.options().stream()
                        .map(QuestionsTranslator::toSessionOption)
                        .collect(Collectors.toList()));
    }

    private static SessionOption toSessionOption(OptionView view) {
        return new SessionOption(view.id(), view.text(), view.correct());
    }

    /** Exhaustive on purpose: a new question type does not compile until it is translated here. */
    private static QuestionKind toKind(QuestionType type) {
        return switch (type) {
            case SINGLE_PICK -> QuestionKind.SINGLE_PICK;
            case MULTI_PICK -> QuestionKind.MULTI_PICK;
            case DECISION -> QuestionKind.DECISION;
        };
    }
}
