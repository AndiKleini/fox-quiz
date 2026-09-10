package com.quizzler.api.questions.dto;

import java.util.List;

import com.quizzler.api.questions.api.QuestionType;

public class MultiPickQuestionDto extends QuestionDto {

    private final int correctOptionCount;

    public MultiPickQuestionDto(Long id,
                                QuestionType type,
                                String title,
                                String text,
                                int correctOptionCount,
                                List<QuestionOptionDto> options) {
        super(id, type, title, text, options);
        this.correctOptionCount = correctOptionCount;
    }

    public int getCorrectOptionCount() {
        return correctOptionCount;
    }
}
