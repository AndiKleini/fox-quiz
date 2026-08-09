package com.quizzler.api.dto;

import com.quizzler.api.domain.QuestionType;

public class QuestionDescriptorDto {

    private final Long id;
    private final QuestionType type;

    public QuestionDescriptorDto(Long id, QuestionType type) {
        this.id = id;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public QuestionType getType() {
        return type;
    }
}
