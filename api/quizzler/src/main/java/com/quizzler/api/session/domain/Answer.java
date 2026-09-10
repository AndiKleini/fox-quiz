package com.quizzler.api.session.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "answer")
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_attempt_id", nullable = false)
    private QuizAttempt attempt;

    @Column(name = "question_id", nullable = false)
    private long questionId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "answer_selected_option",
            joinColumns = @JoinColumn(name = "answer_id", nullable = false))
    @Column(name = "option_id", nullable = false)
    private Set<Long> selectedOptionIds = new LinkedHashSet<>();

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    protected Answer() {
    }

    public Answer(QuizAttempt attempt, long questionId, Collection<Long> selectedOptionIds, Instant submittedAt) {
        this.attempt = attempt;
        this.questionId = questionId;
        this.selectedOptionIds.addAll(selectedOptionIds);
        this.submittedAt = submittedAt;
    }

    public Long getId() {
        return id;
    }

    public QuizAttempt getAttempt() {
        return attempt;
    }

    public long getQuestionId() {
        return questionId;
    }

    public Set<Long> getSelectedOptionIds() {
        return selectedOptionIds;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
