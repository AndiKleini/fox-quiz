package com.quizzler.api.questions.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.domain.MultiPickQuestion;
import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.dto.MultiPickQuestionDto;
import com.quizzler.api.questions.dto.QuestionOptionDto;
import com.quizzler.api.questions.dto.SinglePickQuestionDto;
import com.quizzler.api.questions.repository.QuestionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class QuestionControllerTests {

    private static final String QUESTION_TITLE = "Layered architecture question";
    private static final String QUESTION_TEXT = "Which quality is best improved by a layered architecture?";
    private static final String OPTION_TEXT_1 = "Runtime efficiency.";
    private static final String OPTION_TEXT_2 = "Flexibility in modifying the system.";

    @Autowired
    private QuestionRepository questionRepository;

    private static Long seededQuestionId = 0L;
    private Long firstOptionId;
    private Long secondOptionId;

    @BeforeEach
    void seedTestQuestion() {
        if (seededQuestionId != 0) {
            questionRepository.deleteById(seededQuestionId);
        }

        SinglePickQuestion question = new SinglePickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        question.addOption(new QuestionOption(OPTION_TEXT_1, OptionState.INCORRECT));
        question.addOption(new QuestionOption(OPTION_TEXT_2, OptionState.CORRECT));
        SinglePickQuestion saved = questionRepository.save(question);

        seededQuestionId = saved.getId();
        firstOptionId = saved.getOptions().get(0).getId();
        secondOptionId = saved.getOptions().get(1).getId();
    }

    @Test
    public void getSinglePickQuestion_when_exists_returns_expected_dto(@Autowired WebTestClient webTestClient) {
        SinglePickQuestionDto expected = new SinglePickQuestionDto(
                seededQuestionId,
                QuestionType.SINGLE_PICK,
                QUESTION_TITLE,
                QUESTION_TEXT,
                List.of(
                        new QuestionOptionDto(firstOptionId, OPTION_TEXT_1),
                        new QuestionOptionDto(secondOptionId, OPTION_TEXT_2)
                ));

        webTestClient.get().uri("/question/{id}", seededQuestionId).exchange()
                .expectStatus().isOk()
                .expectBody(SinglePickQuestionDto.class)
                .value(dto -> assertThat(dto).usingRecursiveComparison().isEqualTo(expected));
    }

    @Test
    public void getMultiPickQuestion_when_exists_returns_dto_with_correct_option_count(
            @Autowired WebTestClient webTestClient) {
        MultiPickQuestion question = new MultiPickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        question.addOption(new QuestionOption(OPTION_TEXT_1, OptionState.CORRECT));
        question.addOption(new QuestionOption(OPTION_TEXT_2, OptionState.INCORRECT));
        final String anotherOptionText = "A further correct option.";
        question.addOption(new QuestionOption(anotherOptionText, OptionState.CORRECT));
        Long multiPickQuestionId = questionRepository.save(question).getId();

        webTestClient.get().uri("/question/{id}", multiPickQuestionId).exchange()
                .expectStatus().isOk()
                .expectBody(MultiPickQuestionDto.class)
                .value(dto -> {
                    assertThat(dto.getType()).isEqualTo(QuestionType.MULTI_PICK);
                    assertThat(dto.getCorrectOptionCount()).isEqualTo(2);
                    assertThat(dto.getOptions()).extracting(QuestionOptionDto::getText)
                            .containsExactly(OPTION_TEXT_1, OPTION_TEXT_2, anotherOptionText);
                });
    }

    @Test
    public void getMultiPickQuestion_when_exists_then_the_payload_does_not_disclose_the_correct_options(
            @Autowired WebTestClient webTestClient) {
        MultiPickQuestion question = new MultiPickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        question.addOption(new QuestionOption(OPTION_TEXT_1, OptionState.CORRECT));
        question.addOption(new QuestionOption(OPTION_TEXT_2, OptionState.INCORRECT));
        Long multiPickQuestionId = questionRepository.save(question).getId();

        webTestClient.get().uri("/question/{id}", multiPickQuestionId).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.correctOptionCount").isEqualTo(1)
                .jsonPath("$.options[0].state").doesNotExist()
                .jsonPath("$.options[0].correct").doesNotExist()
                .jsonPath("$.correctOptionId").doesNotExist()
                .jsonPath("$.correctOptionIds").doesNotExist();
    }

    @Test
    public void getSinglePickQuestion_when_not_exists_returns_404(@Autowired WebTestClient webTestClient) {
        long missingId = seededQuestionId + 9999L;

        webTestClient.get().uri("/question/{id}", missingId).exchange()
                .expectStatus().isNotFound();
    }

    @Test
    public void getSinglePickQuestion_when_not_exists_then_the_error_does_not_echo_the_request_path(@Autowired WebTestClient webTestClient) {
        long missingId = seededQuestionId + 9999L;

        webTestClient.get().uri("/question/{id}", missingId).exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.path").doesNotExist()
                .jsonPath("$.message").doesNotExist();
    }
}
