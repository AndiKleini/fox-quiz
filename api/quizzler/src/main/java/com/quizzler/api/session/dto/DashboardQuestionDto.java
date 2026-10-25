package com.quizzler.api.session.dto;

import java.util.List;

import com.quizzler.api.session.domain.question.QuestionKind;

/**
 * One entry of the dashboard's question list (REQ_5), carrying the question's identity and
 * the figures of the answers submitted for it.
 *
 * The three states of a list entry are derived from the figures rather than transported
 * separately: {@code answerCount == 0} is <i>unanswered</i>, {@code incorrectCount > 0} is
 * <i>marked</i>, and everything else is answered correctly by all quizzers who reached it.
 */
public class DashboardQuestionDto {

    private final Long questionId;
    private final int position;
    private final String title;
    private final String text;
    private final QuestionKind type;
    private final int answerCount;
    private final int correctCount;
    private final int incorrectCount;
    private final String positiveCategory;
    private final String negativeCategory;
    private final List<DashboardOptionDto> options;
    public DashboardQuestionDto(Long questionId,
                                int position,
                                String title,
                                String text,
                                QuestionKind type,
                                int answerCount,
                                int correctCount,
                                int incorrectCount,
                                String positiveCategory,
                                String negativeCategory,
                                List<DashboardOptionDto> options) {
        this.questionId = questionId;
        this.position = position;
        this.title = title;
        this.text = text;
        this.type = type;
        this.answerCount = answerCount;
        this.correctCount = correctCount;
        this.incorrectCount = incorrectCount;
        this.positiveCategory = positiveCategory;
        this.negativeCategory = negativeCategory;
        this.options = options == null ? List.of() : List.copyOf(options);
    }

    public Long getQuestionId() {
        return questionId;
    }

    /** 0-based position of the question in the session's question list; defines the list order. */
    public int getPosition() {
        return position;
    }

    public String getTitle() {
        return title;
    }

    /** Wording of the question, displayed by the dashboard in the expanded state of an entry. */
    public String getText() {
        return text;
    }

    public QuestionKind getType() {
        return type;
    }

    /**
     * Number of answers counted for this question — the denominator of all figures below.
     * Attempts that never reached the question are not counted, and several answers of the
     * same attempt count once.
     */
    public int getAnswerCount() {
        return answerCount;
    }

    /** Counted answers whose selection equals the question's set of correct options. */
    public int getCorrectCount() {
        return correctCount;
    }

    /** Counted answers that differ from the correct set, partially correct ones included. */
    public int getIncorrectCount() {
        return incorrectCount;
    }

    /** Label of the positive category of a Decision question, {@code null} for other types. */
    public String getPositiveCategory() {
        return positiveCategory;
    }

    /** Label of the negative category of a Decision question, {@code null} for other types. */
    public String getNegativeCategory() {
        return negativeCategory;
    }

    public List<DashboardOptionDto> getOptions() {
        return options;
    }
}
