package com.quizzler.api.questions.domain;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "question_option")
public class QuestionOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String text;

    @Convert(converter = OptionStateConverter.class)
    @Column(name = "state", nullable = false)
    private OptionState state = OptionState.INCORRECT;

    protected QuestionOption() {
    }

    public QuestionOption(String text) {
        this(text, OptionState.INCORRECT);
    }

    public QuestionOption(String text, OptionState state) {
        this.text = text;
        this.state = state;
    }

    public Long getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public OptionState getState() {
        return state;
    }

    public void setState(OptionState state) {
        this.state = state;
    }

    public boolean isCorrect() {
        return state == OptionState.CORRECT;
    }
}
