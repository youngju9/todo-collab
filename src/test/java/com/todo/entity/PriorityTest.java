package com.todo.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityTest {

    @Test
    void 중요도별_한글_표시명을_반환한다() {
        assertThat(Priority.HIGH.getLabel()).isEqualTo("높음");
        assertThat(Priority.NORMAL.getLabel()).isEqualTo("보통");
        assertThat(Priority.LOW.getLabel()).isEqualTo("낮음");
    }

    @Test
    void 기존_중요도_선언_순서를_유지한다() {
        assertThat(Priority.values()).containsExactly(
                Priority.HIGH,
                Priority.NORMAL,
                Priority.LOW
        );
    }
}
