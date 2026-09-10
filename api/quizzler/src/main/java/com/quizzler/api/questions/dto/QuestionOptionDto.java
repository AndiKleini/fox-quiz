package com.quizzler.api.questions.dto;

/**
 * Wire format of an option. Deliberately omits the option state, so that the correct
 * options are never disclosed with the question.
 */
public class QuestionOptionDto {

    private final Long id;
    private final String text;

    public QuestionOptionDto(Long id, String text) {
        this.id = id;
        this.text = text;
    }

    public Long getId() {
        return id;
    }

    public String getText() {
        return text;
    }
}
