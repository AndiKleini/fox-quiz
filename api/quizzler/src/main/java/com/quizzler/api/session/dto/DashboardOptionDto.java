package com.quizzler.api.session.dto;

/**
 * Per-option figures of a question in the trainer dashboard (REQ_5).
 *
 * Unlike {@code QuestionOptionDto}, this wire format <b>discloses the solution</b>: it is
 * served only through the trainer-facing dashboard, never through the question endpoint an
 * attempt uses.
 */
public class DashboardOptionDto {

    private final Long optionId;
    private final String text;
    private final boolean correct;
    private final int pickedCount;
    public DashboardOptionDto(Long optionId, String text, boolean correct, int pickedCount) {
        this.optionId = optionId;
        this.text = text;
        this.correct = correct;
        this.pickedCount = pickedCount;
    }

    public Long getOptionId() {
        return optionId;
    }

    public String getText() {
        return text;
    }

    /**
     * Whether picking this option is part of the correct solution. Refers to the question
     * definition, not to any individual answer.
     */
    public boolean isCorrect() {
        return correct;
    }

    /**
     * How many of the counted answers picked this option. For SinglePick and MultiPick that
     * means the option was part of the submitted selection; for Decision it means the option
     * was mapped to the question's first (positive) category.
     *
     * The share is derived by the client from this count and
     * {@link DashboardQuestionDto#getAnswerCount()} — the wire format carries counts only.
     */
    public int getPickedCount() {
        return pickedCount;
    }
}
