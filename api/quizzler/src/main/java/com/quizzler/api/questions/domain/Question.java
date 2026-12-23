package com.quizzler.api.questions.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.DiscriminatorColumn;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.FetchType;
import javax.persistence.Inheritance;
import javax.persistence.InheritanceType;
import javax.persistence.JoinColumn;
import javax.persistence.OneToMany;
import javax.persistence.OrderBy;
import javax.persistence.Table;

import com.quizzler.api.questions.api.QuestionType;

@Entity
@Table(name = "question")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type")
public abstract class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String text;

    /** Identifies the question by its content, {@code null} if it was not created by the factory. */
    @Column(name = "content_key", unique = true, length = 64)
    private String contentKey;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "question_id", nullable = false)
    @OrderBy("id ASC")
    private List<QuestionOption> options = new ArrayList<>();

    protected Question() {
    }

    protected Question(String title, String text) {
        this.title = title;
        this.text = text;
    }

    public abstract QuestionType getType();

    public List<QuestionOption> getOptions() {
        return options;
    }

    public void addOption(QuestionOption option) {
        this.options.add(option);
    }

    public List<Long> getCorrectOptionIds() {
        return options.stream()
                .filter(QuestionOption::isCorrect)
                .map(QuestionOption::getId)
                .collect(Collectors.toList());
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public String getContentKey() {
        return contentKey;
    }

    void setContentKey(String contentKey) {
        this.contentKey = contentKey;
    }
}
