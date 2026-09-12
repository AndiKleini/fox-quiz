package com.quizzler.api.questions.service;

import java.util.List;
import java.util.stream.Collectors;

import com.quizzler.api.questions.domain.DecisionQuestion;
import com.quizzler.api.questions.domain.MultiPickQuestion;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.dto.DecisionQuestionDto;
import com.quizzler.api.questions.dto.MultiPickQuestionDto;
import com.quizzler.api.questions.dto.QuestionDto;
import com.quizzler.api.questions.dto.QuestionOptionDto;
import com.quizzler.api.questions.dto.SinglePickQuestionDto;
import com.quizzler.api.questions.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;

    public QuestionService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Transactional(readOnly = true)
    public QuestionDto getQuestion(long questionId) {
        Question question = questionRepository.findById(questionId).orElse(null);
        if (question == null) {
            return null;
        }

        if (question instanceof SinglePickQuestion) {
            return toDto((SinglePickQuestion) question);
        } else if (question instanceof MultiPickQuestion) {
            return toDto((MultiPickQuestion) question);
        } else if (question instanceof DecisionQuestion) {
            return toDto((DecisionQuestion) question);
        }

        // this code can only be reached if a new question type is added to the system that is not yet supported by this service
        // we keep this check for future-proofing
        // this code has also no test coverage
        throw new RuntimeException("Question " + questionId + " has unsupported type: " +question.getType()); 
    }

    private SinglePickQuestionDto toDto(SinglePickQuestion question) {
        return new SinglePickQuestionDto(
                question.getId(),
                question.getType(),
                question.getTitle(),
                question.getText(),
                toDto(question.getOptions()));
    }

    private MultiPickQuestionDto toDto(MultiPickQuestion question) {
        return new MultiPickQuestionDto(
                question.getId(),
                question.getType(),
                question.getTitle(),
                question.getText(),
                question.getCorrectOptionCount(),
                toDto(question.getOptions()));
    }

    private DecisionQuestionDto toDto(DecisionQuestion question) {
        return new DecisionQuestionDto(
                question.getId(),
                question.getType(),
                question.getTitle(),
                question.getText(),
                question.getPositiveCategory(),
                question.getNegativeCategory(),
                toDto(question.getOptions()));
    }

    private List<QuestionOptionDto> toDto(List<QuestionOption> options) {
        return options.stream()
                .map(option -> new QuestionOptionDto(option.getId(), option.getText()))
                .collect(Collectors.toList());
    }
}
