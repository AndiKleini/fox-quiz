package com.quizzler.api.session.dto;

import com.quizzler.api.session.domain.question.QuestionKind;

public class QuestionDescriptorDto {

    private final Long id;
    private final QuestionKind type;

    public QuestionDescriptorDto(Long id, QuestionKind type) {
        this.id = id;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public QuestionKind getType() {
        return type;
    }
}
