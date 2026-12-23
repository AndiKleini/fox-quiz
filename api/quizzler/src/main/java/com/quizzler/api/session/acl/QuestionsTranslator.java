package com.quizzler.api.session.acl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.quizzler.api.questions.api.InvalidQuestionException;
import com.quizzler.api.questions.api.NewQuestion;
import com.quizzler.api.questions.api.OptionView;
import com.quizzler.api.questions.api.QuestionCommands;
import com.quizzler.api.questions.api.QuestionQueries;
import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.api.QuestionView;
import com.quizzler.api.session.domain.question.InvalidQuestionDefinitionException;
import com.quizzler.api.session.domain.question.QuestionDefinition;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.domain.question.QuestionLookup;
import com.quizzler.api.session.domain.question.QuestionRegistry;
import com.quizzler.api.session.domain.question.SessionOption;
import com.quizzler.api.session.domain.question.SessionQuestion;
import com.quizzler.api.session.domain.question.Solution;
import org.springframework.stereotype.Component;

@Component
class QuestionsTranslator implements QuestionLookup, QuestionRegistry {

    private final QuestionQueries questionQueries;
    private final QuestionCommands questionCommands;

    QuestionsTranslator(QuestionQueries questionQueries, QuestionCommands questionCommands) {
        this.questionQueries = questionQueries;
        this.questionCommands = questionCommands;
    }

    @Override
    public void validate(QuestionDefinition definition) {
        try {
            questionCommands.validate(toNewQuestion(definition));
        } catch (InvalidQuestionException e) {
            throw new InvalidQuestionDefinitionException(e.getMessage(), e);
        }
    }

    @Override
    public List<Long> register(List<QuestionDefinition> definitions) {
        return questionCommands.createIfAbsent(
                definitions.stream().map(QuestionsTranslator::toNewQuestion).toList());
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

    private static NewQuestion toNewQuestion(QuestionDefinition definition) {
        return new NewQuestion(
                toType(definition.kind()),
                definition.title(),
                definition.text(),
                definition.positiveCategory(),
                definition.negativeCategory(),
                definition.options(),
                definition.correctOptions());
    }

    private static QuestionType toType(QuestionKind kind) {
        return switch (kind) {
            case SINGLE_PICK -> QuestionType.SINGLE_PICK;
            case MULTI_PICK -> QuestionType.MULTI_PICK;
            case DECISION -> QuestionType.DECISION;
            case UNKNOWN -> throw new InvalidQuestionException("must be a SINGLE_PICK, MULTI_PICK or DECISION question");
        };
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
