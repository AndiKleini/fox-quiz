package com.quizzler.api.session.domain.question;

/** A {@link QuestionDefinition} cannot become a question. The message names the violated rule. */
public class InvalidQuestionDefinitionException extends RuntimeException {

    public InvalidQuestionDefinitionException(String violatedRule, Throwable cause) {
        super(violatedRule, cause);
    }
}
