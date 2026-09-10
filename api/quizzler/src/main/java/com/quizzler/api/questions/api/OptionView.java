package com.quizzler.api.questions.api;

/**
 * Immutable view of an option of a {@link QuestionView}.
 *
 * @param correct whether the option is in state {@code CORRECT} — for a
 *                {@link QuestionType#DECISION} question whether it belongs to the positive category
 */
public record OptionView(long id, String text, boolean correct) {
}
