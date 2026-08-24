package com.quizzler.api.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "quiz_session")
public class QuizSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private String publicId;

    /**
     * Human readable label of the session (REQ_7). Optional and not unique — it is what the
     * trainer searches and recognises, never what addresses the session. A session without a
     * name is listed under its public id.
     */
    @Column(name = "name")
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_specification_id", nullable = false)
    private QuizSpecification specification;

    protected QuizSession() {
    }

    public QuizSession(String publicId, QuizSpecification specification) {
        this(publicId, null, specification);
    }

    public QuizSession(String publicId, String name, QuizSpecification specification) {
        this.publicId = publicId;
        this.name = name;
        this.specification = specification;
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

    public void setName(String name) {
        this.name = name;
    }

    public QuizSpecification getSpecification() {
        return specification;
    }
}
