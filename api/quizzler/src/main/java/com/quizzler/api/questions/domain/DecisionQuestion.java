package com.quizzler.api.questions.domain;

import javax.persistence.Column;
import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;

import com.quizzler.api.questions.api.QuestionType;

/**
 * Question whose options have to be mapped to one of two categories named by the question
 * itself, e.g. <i>is affected</i> / <i>is not affected</i>.
 *
 * The category an option belongs to is its {@link OptionState}: options in state
 * {@link OptionState#CORRECT} belong to the positive category, all others to the negative
 * one. The question therefore needs no per-option data beyond the two labels, which live in
 * two nullable columns of the shared {@code question} table (see the ADR in the arc42 doc).
 */
@Entity
@DiscriminatorValue("DECISION")
public class DecisionQuestion extends Question {

    @Column(name = "positive_category")
    private String positiveCategory;

    @Column(name = "negative_category")
    private String negativeCategory;

    protected DecisionQuestion() {
        super();
    }

    public DecisionQuestion(String title, String text, String positiveCategory, String negativeCategory) {
        super(title, text);
        this.positiveCategory = positiveCategory;
        this.negativeCategory = negativeCategory;
    }

    @Override
    public QuestionType getType() {
        return QuestionType.DECISION;
    }

    /** Positive category: the options in state {@link OptionState#CORRECT}, presented first. */
    public String getPositiveCategory() {
        return positiveCategory;
    }

    /** Negative category: all remaining options, presented second. */
    public String getNegativeCategory() {
        return negativeCategory;
    }
}
