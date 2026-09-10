package com.quizzler.api.questions.dto;

import java.util.List;

import com.quizzler.api.questions.api.QuestionType;

public class SinglePickQuestionDto extends QuestionDto {

    public SinglePickQuestionDto(Long id,
                                 QuestionType type,
                                 String title,
                                 String text,
                                 List<QuestionOptionDto> options) {
        super(id, type, title, text, options);
    }
}
