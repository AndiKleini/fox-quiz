package com.quizzler.api.questions.dto;

import java.util.List;

import com.quizzler.api.questions.api.QuestionType;

/**
 * Wire format of a decision question. It carries the two category labels in presentation
 * order but — like the other question DTOs — nothing about which option belongs where.
 */
public class DecisionQuestionDto extends QuestionDto {

    private final String positiveCategory;
    private final String negativeCategory;

    public DecisionQuestionDto(Long id,
                               QuestionType type,
                               String title,
                               String text,
                               String positiveCategory,
                               String negativeCategory,
                               List<QuestionOptionDto> options) {
        super(id, type, title, text, options);
        this.positiveCategory = positiveCategory;
        this.negativeCategory = negativeCategory;
    }

    public String getPositiveCategory() {
        return positiveCategory;
    }

    public String getNegativeCategory() {
        return negativeCategory;
    }
}
