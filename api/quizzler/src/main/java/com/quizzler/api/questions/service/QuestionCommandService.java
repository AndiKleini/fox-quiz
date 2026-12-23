package com.quizzler.api.questions.service;

import java.util.List;

import com.quizzler.api.questions.api.NewQuestion;
import com.quizzler.api.questions.api.QuestionCommands;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.domain.QuestionFactory;
import com.quizzler.api.questions.repository.QuestionRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Serves the published {@link QuestionCommands} of the questions context.
 *
 * Deliberately not transactional: every question is committed on its own by the repository.
 */
@Service
public class QuestionCommandService implements QuestionCommands {

    private final QuestionFactory questionFactory;
    private final QuestionRepository questionRepository;

    public QuestionCommandService(QuestionFactory questionFactory, QuestionRepository questionRepository) {
        this.questionFactory = questionFactory;
        this.questionRepository = questionRepository;
    }

    @Override
    public void validate(NewQuestion question) {
        questionFactory.create(question);
    }

    @Override
    public List<Long> createIfAbsent(List<NewQuestion> questions) {
        return questions.stream()
                .map(questionFactory::create)
                .map(this::saveIfAbsent)
                .toList();
    }

    private Long saveIfAbsent(Question question) {
        String contentKey = question.getContentKey();
        return questionRepository.findByContentKey(contentKey).map(Question::getId)
                .orElseGet(() -> save(question, contentKey));
    }

    private Long save(Question question, String contentKey) {
        try {
            return questionRepository.save(question).getId();
        } catch (DataIntegrityViolationException e) {
            // a concurrent import may have stored the same question in the meantime
            return questionRepository.findByContentKey(contentKey).map(Question::getId).orElseThrow(() -> e);
        }
    }
}
