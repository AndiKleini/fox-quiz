package com.quizzler.api.session.acl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.quizzler.api.questions.api.InvalidQuestionException;
import com.quizzler.api.questions.api.NewQuestion;
import com.quizzler.api.questions.api.OptionView;
import com.quizzler.api.questions.api.QuestionCommands;
import com.quizzler.api.questions.api.QuestionQueries;
import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.api.QuestionView;
import com.quizzler.api.session.domain.question.InvalidQuestionDefinitionException;
import com.quizzler.api.session.domain.question.QuestionDefinition;
import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.domain.question.SessionOption;
import com.quizzler.api.session.domain.question.SessionQuestion;
import com.quizzler.api.session.domain.question.Solution;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionsTranslatorTests {

    private static final long FIRST_QUESTION_ID = 42L;
    private static final long SECOND_QUESTION_ID = 43L;
    private static final long THIRD_QUESTION_ID = 44L;

    @Mock
    private QuestionQueries questionQueries;

    @Mock
    private QuestionCommands questionCommands;

    @InjectMocks
    private QuestionsTranslator questionsTranslator;

    @Test
    void findSolution_consists_of_the_correct_options_in_presentation_order() {
        when(questionQueries.findById(FIRST_QUESTION_ID)).thenReturn(Optional.of(question(
                FIRST_QUESTION_ID, QuestionType.MULTI_PICK, option(3L, true), option(1L, false), option(2L, true))));

        Optional<Solution> solution = questionsTranslator.findSolution(FIRST_QUESTION_ID);

        assertThat(solution).contains(new Solution(List.of(3L, 2L)));
    }

    @Test
    void findSolution_when_question_not_exists_returns_empty() {
        when(questionQueries.findById(FIRST_QUESTION_ID)).thenReturn(Optional.empty());

        assertThat(questionsTranslator.findSolution(FIRST_QUESTION_ID)).isEmpty();
    }

    @Test
    void findKinds_translates_every_question_type() {
        List<Long> requestedIds = List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID, THIRD_QUESTION_ID);
        when(questionQueries.findAllById(requestedIds)).thenReturn(List.of(
                question(FIRST_QUESTION_ID, QuestionType.SINGLE_PICK),
                question(SECOND_QUESTION_ID, QuestionType.MULTI_PICK),
                question(THIRD_QUESTION_ID, QuestionType.DECISION)));

        Map<Long, QuestionKind> kinds = questionsTranslator.findKinds(requestedIds);

        assertThat(kinds).isEqualTo(Map.of(
                FIRST_QUESTION_ID, QuestionKind.SINGLE_PICK,
                SECOND_QUESTION_ID, QuestionKind.MULTI_PICK,
                THIRD_QUESTION_ID, QuestionKind.DECISION));
    }

    @Test
    void findQuestions_translates_the_questions_found_with_the_options_of_the_positive_category_as_solution() {
        List<Long> requestedIds = List.of(FIRST_QUESTION_ID, SECOND_QUESTION_ID);
        when(questionQueries.findAllById(requestedIds)).thenReturn(List.of(new QuestionView(
                FIRST_QUESTION_ID, QuestionType.DECISION, "Title", "Text", "is affected", "is not affected",
                List.of(option(1L, true), option(2L, false)))));

        Map<Long, SessionQuestion> questions = questionsTranslator.findQuestions(requestedIds);

        SessionQuestion expected = new SessionQuestion(
                FIRST_QUESTION_ID, QuestionKind.DECISION, "Title", "Text", "is affected", "is not affected",
                List.of(new SessionOption(1L, "Option 1", true), new SessionOption(2L, "Option 2", false)));
        assertThat(questions).isEqualTo(Map.of(FIRST_QUESTION_ID, expected));
        assertThat(expected.solution()).isEqualTo(new Solution(List.of(1L)));
    }

    @Test
    void register_translates_the_definitions_and_returns_the_ids_in_their_order() {
        when(questionCommands.createIfAbsent(List.of(
                new NewQuestion(QuestionType.DECISION, "First", "Text", "yes", "no", List.of("a", "b"), Set.of("b")),
                new NewQuestion(QuestionType.SINGLE_PICK, "Second", "Text", null, null, List.of("a", "b"), Set.of("a")))))
                .thenReturn(List.of(SECOND_QUESTION_ID, FIRST_QUESTION_ID));

        List<Long> questionIds = questionsTranslator.register(List.of(
                new QuestionDefinition(QuestionKind.DECISION, "First", "Text", "yes", "no", List.of("a", "b"), Set.of("b")),
                new QuestionDefinition(QuestionKind.SINGLE_PICK, "Second", "Text", null, null, List.of("a", "b"), Set.of("a"))));

        assertThat(questionIds).containsExactly(SECOND_QUESTION_ID, FIRST_QUESTION_ID);
    }

    @Test
    void validate_reports_a_violated_rule_in_terms_of_the_session_context() {
        doThrow(new InvalidQuestionException("the rule")).when(questionCommands).validate(any());

        assertThatThrownBy(() -> questionsTranslator.validate(new QuestionDefinition(
                QuestionKind.SINGLE_PICK, "Title", "Text", null, null, List.of("a", "b"), Set.of())))
                .isInstanceOf(InvalidQuestionDefinitionException.class)
                .hasMessage("the rule");
    }

    private static QuestionView question(long id, QuestionType type, OptionView... options) {
        return new QuestionView(id, type, "Question " + id, "Text of question " + id, null, null, List.of(options));
    }

    private static OptionView option(long id, boolean correct) {
        return new OptionView(id, "Option " + id, correct);
    }
}
