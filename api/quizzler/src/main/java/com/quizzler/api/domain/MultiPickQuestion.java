package com.quizzler.api.domain;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;

@Entity
@DiscriminatorValue("MULTI_PICK")
public class MultiPickQuestion extends Question {

    protected MultiPickQuestion() {
        super();
    }

    public MultiPickQuestion(String title, String text) {
        super(title, text);
    }

    @Override
    public QuestionType getType() {
        return QuestionType.MULTI_PICK;
    }

    public int getCorrectOptionCount() {
        return getCorrectOptionIds().size();
    }
}
