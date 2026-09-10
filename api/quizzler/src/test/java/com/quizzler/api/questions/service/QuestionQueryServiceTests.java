package com.quizzler.api.questions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.quizzler.api.questions.api.OptionView;
import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.api.QuestionView;
import com.quizzler.api.questions.domain.DecisionQuestion;
import com.quizzler.api.questions.domain.MultiPickQuestion;
import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class QuestionQueryServiceTests {

    private static final long QUESTION_ID = 42L;
    private static final long OTHER_QUESTION_ID = 43L;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private QuestionQueryService questionQueryService;

    @Test
    void findById_discloses_which_options_are_correct() {
        MultiPickQuestion question = withOptions(new MultiPickQuestion("Title", "Text"), QUESTION_ID,
                option(1L, OptionState.CORRECT), option(2L, OptionState.INCORRECT), option(3L, OptionState.CORRECT));
        when(questionRepository.findById(QUESTION_ID)).thenReturn(Optional.of(question));

        Optional<QuestionView> view = questionQueryService.findById(QUESTION_ID);

        QuestionView expected = new QuestionView(QUESTION_ID, QuestionType.MULTI_PICK, "Title", "Text", null, null,
                List.of(optionView(1L, true), optionView(2L, false), optionView(3L, true)));
        assertThat(view).contains(expected);
    }

    @Test
    void findById_carries_the_categories_of_a_decision_question() {
        DecisionQuestion question = withOptions(
                new DecisionQuestion("Title", "Text", "is affected", "is not affected"), QUESTION_ID,
                option(1L, OptionState.CORRECT), option(2L, OptionState.INCORRECT));
        when(questionRepository.findById(QUESTION_ID)).thenReturn(Optional.of(question));

        Optional<QuestionView> view = questionQueryService.findById(QUESTION_ID);

        QuestionView expected = new QuestionView(QUESTION_ID, QuestionType.DECISION, "Title", "Text",
                "is affected", "is not affected", List.of(optionView(1L, true), optionView(2L, false)));
        assertThat(view).contains(expected);
    }

    @Test
    void findById_when_question_not_exists_returns_empty() {
        when(questionRepository.findById(QUESTION_ID)).thenReturn(Optional.empty());

        assertThat(questionQueryService.findById(QUESTION_ID)).isEmpty();
    }

    @Test
    void findAllById_returns_a_view_of_every_question_found() {
        List<Long> requestedIds = List.of(QUESTION_ID, OTHER_QUESTION_ID);
        SinglePickQuestion question = withOptions(new SinglePickQuestion("Title", "Text"), QUESTION_ID,
                option(1L, OptionState.CORRECT));
        when(questionRepository.findAllById(requestedIds)).thenReturn(List.of(question));

        List<QuestionView> views = questionQueryService.findAllById(requestedIds);

        QuestionView expected = new QuestionView(QUESTION_ID, QuestionType.SINGLE_PICK, "Title", "Text", null, null,
                List.of(optionView(1L, true)));
        assertThat(views).containsExactly(expected);
    }

    private static QuestionOption option(long id, OptionState state) {
        QuestionOption option = new QuestionOption("Option " + id, state);
        ReflectionTestUtils.setField(option, "id", id);
        return option;
    }

    private static OptionView optionView(long id, boolean correct) {
        return new OptionView(id, "Option " + id, correct);
    }

    private static <T extends Question> T withOptions(T question, long id, QuestionOption... options) {
        ReflectionTestUtils.setField(question, "id", id);
        for (QuestionOption option : options) {
            question.addOption(option);
        }
        return question;
    }
}
