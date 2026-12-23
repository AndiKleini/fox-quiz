package com.quizzler.api.questions.api;

/** A {@link NewQuestion} breaks a rule of its question type. The message names the rule only. */
public class InvalidQuestionException extends RuntimeException {

    public InvalidQuestionException(String violatedRule) {
        super(violatedRule);
    }
}
