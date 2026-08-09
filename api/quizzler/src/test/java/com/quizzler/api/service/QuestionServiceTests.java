package com.quizzler.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;

import com.quizzler.api.domain.OptionState;
import com.quizzler.api.domain.QuestionOption;
import com.quizzler.api.domain.SinglePickQuestion;
import com.quizzler.api.dto.QuestionOptionDto;
import com.quizzler.api.domain.QuestionType;
import com.quizzler.api.dto.QuestionDto;
import com.quizzler.api.dto.SinglePickQuestionDto;
import com.quizzler.api.repository.QuestionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTests {

    private static final String QUESTION_TITLE = "Layered architecture question";
    private static final String QUESTION_TEXT = "Which quality is best improved by a layered architecture?";
    private static final String OPTION_TEXT_1 = "Runtime efficiency.";
    private static final String OPTION_TEXT_2 = "Flexibility in modifying the system.";
    private static final String OPTION_TEXT_3 = "Runtime configurability.";
    private static final String OPTION_TEXT_4 = "Non-repudiability.";

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private QuestionService questionService;

    private SinglePickQuestion seededQuestion;

    @BeforeEach
    void setUp() {
        long[] optionIds = new long[]{10L, 20L, 30L, 40L};
        SinglePickQuestion question = new SinglePickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        ReflectionTestUtils.setField(question, "id", 42L);
        for (int i = 0; i < optionIds.length; i++) {
            QuestionOption option = new QuestionOption(
                    new String[]{OPTION_TEXT_1, OPTION_TEXT_2, OPTION_TEXT_3, OPTION_TEXT_4}[i],
                    optionIds[i] == 20L ? OptionState.CORRECT : OptionState.INCORRECT);
            ReflectionTestUtils.setField(option, "id", optionIds[i]);
            question.addOption(option);
        }
        seededQuestion = question;
    }

    @Test
    void getSinglePickQuestion_which_exists_is_returned() {
        when(questionRepository.findById(42L)).thenReturn(Optional.of(seededQuestion));

        SinglePickQuestionDto expectedDto = new SinglePickQuestionDto(
                42L,
                QuestionType.SINGLE_PICK,
                QUESTION_TITLE,
                QUESTION_TEXT,
                List.of(
                        new QuestionOptionDto(10L, OPTION_TEXT_1),
                        new QuestionOptionDto(20L, OPTION_TEXT_2),
                        new QuestionOptionDto(30L, OPTION_TEXT_3),
                        new QuestionOptionDto(40L, OPTION_TEXT_4)
                )
        );

        QuestionDto dto = questionService.getQuestion(42L);

        assertThat(dto).usingRecursiveComparison().isEqualTo(expectedDto);
    }

    @Test
    void getSinglePickQuestion_when_not_exists_throws() {
        when(questionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> questionService.getQuestion(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
