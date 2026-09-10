package com.quizzler.api.session.domain.question;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class SolutionTests {

    @Test
    void isSolvedBy_the_complete_selection_in_any_order_is_true() {
        assertThat(new Solution(List.of(1L, 3L)).isSolvedBy(List.of(3L, 1L))).isTrue();
    }

    @Test
    void isSolvedBy_a_partial_selection_is_false() {
        assertThat(new Solution(List.of(1L, 3L)).isSolvedBy(List.of(1L))).isFalse();
    }

    @Test
    void isSolvedBy_a_selection_with_an_option_beyond_the_solution_is_false() {
        assertThat(new Solution(List.of(1L, 3L)).isSolvedBy(List.of(1L, 2L, 3L))).isFalse();
    }

    @Test
    void isSolvedBy_an_empty_selection_solves_an_empty_solution() {
        // a decision question may put all of its options into the negative category
        assertThat(new Solution(List.of()).isSolvedBy(List.of())).isTrue();
    }
}
