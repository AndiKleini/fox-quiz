package com.quizzler.api.questions.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Set;

import com.quizzler.api.questions.api.InvalidQuestionException;
import com.quizzler.api.questions.api.NewQuestion;
import com.quizzler.api.questions.api.QuestionType;

import org.junit.jupiter.api.Test;

class QuestionFactoryTests {

    private static final List<String> OPTIONS = List.of("a", "b", "c");

    private final QuestionFactory questionFactory = new QuestionFactory();

    @Test
    void create_builds_the_question_of_the_given_type_with_its_options_and_solution() {
        Question question = questionFactory.create(decision("yes", "no", Set.of("b")));

        assertThat(question).isInstanceOf(DecisionQuestion.class);
        assertThat(((DecisionQuestion) question).getPositiveCategory()).isEqualTo("yes");
        assertThat(((DecisionQuestion) question).getNegativeCategory()).isEqualTo("no");
        assertThat(question.getOptions())
                .extracting(QuestionOption::getText, QuestionOption::isCorrect)
                .containsExactly(tuple("a", false), tuple("b", true), tuple("c", false));
        assertThat(questionFactory.create(pick(QuestionType.SINGLE_PICK, "a"))).isInstanceOf(SinglePickQuestion.class);
        assertThat(questionFactory.create(pick(QuestionType.MULTI_PICK, "a", "b"))).isInstanceOf(MultiPickQuestion.class);
    }

    @Test
    void create_accepts_a_decision_question_with_all_options_in_the_negative_category() {
        assertThat(questionFactory.create(decision("yes", "no", Set.of())).getOptions())
                .noneMatch(QuestionOption::isCorrect);
    }

    @Test
    void create_rejects_a_question_that_breaks_a_rule_of_its_type() {
        assertRejected(pick(QuestionType.SINGLE_PICK), "exactly one correct option");
        assertRejected(pick(QuestionType.SINGLE_PICK, "a", "b"), "exactly one correct option");
        assertRejected(pick(QuestionType.MULTI_PICK, "a"), "at least two correct options");
        assertRejected(decision("yes", " ", Set.of("a")), "both categories");
        assertRejected(pick(QuestionType.SINGLE_PICK, "unknown"), "must appear in options");
        assertRejected(new NewQuestion(QuestionType.SINGLE_PICK, "title", "text", "yes", null, OPTIONS, Set.of("a")),
                "only a DECISION question may name categories");
    }

    @Test
    void create_gives_questions_of_equal_content_the_same_key() {
        assertThat(keyOf(pick(QuestionType.MULTI_PICK, "a", "b")))
                .isEqualTo(keyOf(pick(QuestionType.MULTI_PICK, "b", "a")));
    }

    @Test
    void create_gives_questions_of_different_content_different_keys() {
        assertThat(List.of(
                keyOf(question("title", "text", OPTIONS, Set.of("a"))),
                keyOf(question("titlet", "ext", OPTIONS, Set.of("a"))),
                keyOf(question("title", "text", OPTIONS, Set.of("b"))),
                keyOf(question("title", "text", List.of("b", "a", "c"), Set.of("a")))))
                .doesNotHaveDuplicates();
    }

    private void assertRejected(NewQuestion question, String rule) {
        assertThatThrownBy(() -> questionFactory.create(question))
                .isInstanceOf(InvalidQuestionException.class)
                .hasMessageContaining(rule);
    }

    private String keyOf(NewQuestion question) {
        return questionFactory.create(question).getContentKey();
    }

    private static NewQuestion pick(QuestionType type, String... correctOptions) {
        return new NewQuestion(type, "title", "text", null, null, OPTIONS, Set.of(correctOptions));
    }

    private static NewQuestion question(String title, String text, List<String> options, Set<String> correct) {
        return new NewQuestion(QuestionType.SINGLE_PICK, title, text, null, null, options, correct);
    }

    private static NewQuestion decision(String positive, String negative, Set<String> correctOptions) {
        return new NewQuestion(QuestionType.DECISION, "title", "text", positive, negative, OPTIONS, correctOptions);
    }
}
