package com.quizzler.api.questions.dto;

import java.util.List;

import com.quizzler.api.questions.api.QuestionType;

public abstract class QuestionDto {

    private final Long id;
    private final QuestionType type;
    private final String title;
    private final String text;
    private final List<QuestionOptionDto> options;

    protected QuestionDto(Long id,
                          QuestionType type,
                          String title,
                          String text,
                          List<QuestionOptionDto> options) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.text = text;
        this.options = options == null ? List.of() : List.copyOf(options);
    }

    public Long getId() {
        return id;
    }

    public QuestionType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public List<QuestionOptionDto> getOptions() {
        return options;
    }
}
