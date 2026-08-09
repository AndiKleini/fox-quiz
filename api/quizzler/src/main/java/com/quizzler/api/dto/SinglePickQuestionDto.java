package com.quizzler.api.dto;

import java.util.List;

import com.quizzler.api.domain.QuestionType;

public class SinglePickQuestionDto extends QuestionDto {

    public SinglePickQuestionDto(Long id,
                                 QuestionType type,
                                 String title,
                                 String text,
                                 List<QuestionOptionDto> options) {
        super(id, type, title, text, options);
    }
}
