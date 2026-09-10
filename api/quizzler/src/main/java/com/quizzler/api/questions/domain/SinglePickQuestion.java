package com.quizzler.api.questions.domain;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;

import com.quizzler.api.questions.api.QuestionType;

@Entity
@DiscriminatorValue("SINGLE_PICK")
public class SinglePickQuestion extends Question {

    protected SinglePickQuestion() {
        super();
    }

    public SinglePickQuestion(String title, String text) {
        super(title, text);
    }

    @Override
    public QuestionType getType() {
        return QuestionType.SINGLE_PICK;
    }
}
