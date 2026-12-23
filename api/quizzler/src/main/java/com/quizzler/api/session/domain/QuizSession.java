package com.quizzler.api.session.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OrderColumn;
import javax.persistence.Table;

@Entity
@Table(name = "quiz_session")
public class QuizSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private String publicId;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @ElementCollection
    @CollectionTable(
            name = "quiz_session_question",
            joinColumns = @JoinColumn(name = "quiz_session_id", nullable = false))
    @OrderColumn(name = "position", nullable = false)
    @Column(name = "question_id", nullable = false)
    private List<Long> questionIds = new ArrayList<>();

    protected QuizSession() {
    }

    public QuizSession(String publicId, String name, List<Long> questionIds) {
        this.publicId = publicId;
        this.name = name;
        this.questionIds.addAll(questionIds);
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getName() {
        return name;
    }

    /** Takes over name and questions of an imported session (REQ_11). */
    public void replaceWith(String name, List<Long> questionIds) {
        this.name = name;
        if (!this.questionIds.equals(questionIds)) {
            this.questionIds.clear();
            this.questionIds.addAll(questionIds);
        }
    }

    public List<Long> getQuestionIds() {
        return Collections.unmodifiableList(questionIds);
    }

    public boolean contains(long questionId) {
        return questionIds.contains(questionId);
    }
}
