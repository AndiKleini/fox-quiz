package com.quizzler.api.questions.domain;

import com.quizzler.api.questions.api.InvalidQuestionException;
import com.quizzler.api.questions.api.NewQuestion;
import com.quizzler.api.questions.api.QuestionType;

import org.springframework.stereotype.Component;

import java.util.HashSet;

/** Creates questions of every type and guarantees that they satisfy the rules of their type. */
@Component
public class QuestionFactory {

    /** @throws InvalidQuestionException if the question breaks a rule of its type */
    public Question create(NewQuestion newQuestion) {
        validate(newQuestion);
        Question question = instantiate(newQuestion);
        newQuestion.options().forEach(text -> question.addOption(new QuestionOption(
                text,
                newQuestion.correctOptions().contains(text) ? OptionState.CORRECT : OptionState.INCORRECT)));
        question.setContentKey(QuestionContentKey.of(newQuestion));
        return question;
    }

    private static Question instantiate(NewQuestion question) {
        return switch (question.type()) {
            case SINGLE_PICK -> new SinglePickQuestion(question.title(), question.text());
            case MULTI_PICK -> new MultiPickQuestion(question.title(), question.text());
            case DECISION -> new DecisionQuestion(
                    question.title(), question.text(), question.positiveCategory(), question.negativeCategory());
        };
    }

    private static void validate(NewQuestion question) {
        require(new HashSet<>(question.options()).size() == question.options().size(),
                "options must not contain duplicates");
        // a correct option matching no option would silently change the solution
        require(question.options().containsAll(question.correctOptions()),
                "every entry of correctOptions must appear in options");

        require(question.type() == QuestionType.DECISION
                        || question.positiveCategory() == null && question.negativeCategory() == null,
                "only a DECISION question may name categories");

        int correctCount = question.correctOptions().size();
        switch (question.type()) {
            case SINGLE_PICK -> require(correctCount == 1,
                    "a SINGLE_PICK question must have exactly one correct option");
            case MULTI_PICK -> require(correctCount >= 2,
                    "a MULTI_PICK question must have at least two correct options");
            // all options may belong to the negative category, so no correct option is fine
            case DECISION -> require(!isBlank(question.positiveCategory()) && !isBlank(question.negativeCategory()),
                    "a DECISION question must name both categories");
        }
    }

    private static void require(boolean satisfied, String rule) {
        if (!satisfied) {
            throw new InvalidQuestionException(rule);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
