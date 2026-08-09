package com.quizzler.api.domain;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;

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
