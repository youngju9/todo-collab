package com.todo.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class TodoTest {

    @Test
    void 일회성_일정은_반복_일정이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        assertFalse(todo.isRepeating());
    }

    @Test
    void 반복_요일이_설정되면_반복_일정이다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY,WEDNESDAY,FRIDAY");

        assertTrue(todo.isRepeating());
    }

    @Test
    void 반복_요일이_빈_문자열이면_반복_일정이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "repeatDays", "");

        assertFalse(todo.isRepeating());
    }

    @Test
    void 일회성_일정은_반복_요일에_포함되지_않는다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        assertFalse(todo.isRepeatDay(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 설정한_반복_요일에_포함된다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY,WEDNESDAY,FRIDAY");

        assertTrue(todo.isRepeatDay(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 설정하지_않은_반복_요일에는_포함되지_않는다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY,WEDNESDAY,FRIDAY");

        assertFalse(todo.isRepeatDay(LocalDate.of(2026, 12, 8)));
    }

    @Test
    void 반복_종료일_당일은_포함된다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "repeatEndDate", LocalDate.of(2026, 12, 7));

        assertTrue(todo.isRepeatDay(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 반복_종료일_이후에는_포함되지_않는다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "repeatEndDate", LocalDate.of(2026, 12, 7));

        assertFalse(todo.isRepeatDay(LocalDate.of(2026, 12, 14)));
    }

    @Test
    void 일회성_미완료_일정은_false를_반환한다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        assertFalse(todo.isCompletedOn(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 일회성_완료_일정은_true를_반환한다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted();

        assertTrue(todo.isCompletedOn(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 반복_일정의_완료일이_일치하면_완료이다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "lastCompletedDate", LocalDate.of(2026, 12, 7));

        assertTrue(todo.isCompletedOn(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 반복_일정의_완료일이_다르면_미완료이다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "lastCompletedDate", LocalDate.of(2026, 12, 7));

        assertFalse(todo.isCompletedOn(LocalDate.of(2026, 12, 14)));
    }

    @Test
    void 반복_일정의_완료_기록이_없으면_미완료이다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");

        assertFalse(todo.isCompletedOn(LocalDate.of(2026, 12, 7)));
    }

    @Test
    void 미완료_일회성_일정은_방치_알림_대상이다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        assertTrue(todo.isNeglectTarget());
    }

    @Test
    void 완료한_일정은_방치_알림_대상이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted();

        assertFalse(todo.isNeglectTarget());
    }

    @Test
    void 반복_일정은_방치_알림_대상이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");

        assertFalse(todo.isNeglectTarget());
    }

    @Test
    void 수정일부터_지난_일수를_계산한다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));

        assertEquals(2L, todo.getNeglectedDays(LocalDate.of(2026, 12, 3)));
    }

    @Test
    void 수정한_당일은_방치_일수가_0이다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 23, 59));

        assertEquals(0L, todo.getNeglectedDays(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void 수정일이_없으면_방치_일수는_0이다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        assertEquals(0L, todo.getNeglectedDays(LocalDate.of(2026, 12, 3)));
    }

    @Test
    void 방치_14일째는_잠든_일정이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));

        assertFalse(todo.isSleeping(LocalDate.of(2026, 12, 15)));
    }

    @Test
    void 방치_15일째부터_잠든_일정이다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));

        assertTrue(todo.isSleeping(LocalDate.of(2026, 12, 16)));
    }

    @Test
    void 완료한_일정은_15일이_지나도_잠든_일정이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted();
        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));

        assertFalse(todo.isSleeping(LocalDate.of(2026, 12, 16)));
    }

    @Test
    void 반복_일정은_15일이_지나도_잠든_일정이_아니다() {
        Todo todo = new Todo("테스트", "테스트 내용", null);

        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));

        assertFalse(todo.isSleeping(LocalDate.of(2026, 12, 16)));
    }

    @Test
    void 완료_상태를_바꾸면_방치_알림_일수가_초기화된다() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        ReflectionTestUtils.setField(todo, "notifiedDay", 7);
        todo.toggleCompleted();

        assertNull(todo.getNotifiedDay());
    }
}
