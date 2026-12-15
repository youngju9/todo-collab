package com.todo.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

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

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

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

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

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

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));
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
        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertNull(todo.getNotifiedDay());
    }

    @Test
    void 방치알림_1일째는알림없음() {
        Todo todo = createNeglectedTodo();

        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 2))).isNull();
    }

    @Test
    void 방치알림_2일째알림() {
        Todo todo = createNeglectedTodo();

        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 3))).isEqualTo(2);
    }

    @Test
    void 방치알림_접속안한날이있으면최근알림하나만() {
        Todo todo = createNeglectedTodo();

        // 6일째 접속 → 2일째는 건너뛰고 5일째 알림만
        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 7))).isEqualTo(5);
    }

    @Test
    void 방치알림_이미본알림은다시보이지않음() {
        Todo todo = createNeglectedTodo();
        ReflectionTestUtils.setField(todo, "notifiedDay", 5);

        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 7))).isNull();
        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 8))).isEqualTo(7);
    }

    @Test
    void 방치알림_14일째마지막알림() {
        Todo todo = createNeglectedTodo();

        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 15))).isEqualTo(14);
    }

    @Test
    void 방치알림_잠든일정은알림없음() {
        Todo todo = createNeglectedTodo();

        assertThat(todo.getNeglectAlertDay(LocalDate.of(2026, 12, 16))).isNull();
    }

    @Test
    void 방치알림_완료와반복일정은알림없음() {
        Todo completedTodo = createNeglectedTodo();
        ReflectionTestUtils.setField(completedTodo, "completed", true);

        Todo repeatTodo = createNeglectedTodo();
        ReflectionTestUtils.setField(repeatTodo, "repeatDays", "MONDAY");

        assertThat(completedTodo.getNeglectAlertDay(LocalDate.of(2026, 12, 8))).isNull();
        assertThat(repeatTodo.getNeglectAlertDay(LocalDate.of(2026, 12, 8))).isNull();
    }

    @Test
    void 완료처리_반복일정은완료날짜만기록() {
        Todo todo = new Todo("테스트", "테스트 내용", null);
        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertThat(todo.getLastCompletedDate()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(todo.isCompleted()).isFalse();
        assertThat(todo.isCompletedOn(LocalDate.of(2026, 12, 7))).isTrue();
    }

    @Test
    void 완료처리_반복일정같은날다시누르면되돌리기() {
        Todo todo = new Todo("테스트", "테스트 내용", null);
        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));
        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertThat(todo.getLastCompletedDate()).isNull();
        assertThat(todo.isCompletedOn(LocalDate.of(2026, 12, 7))).isFalse();
    }

    @Test
    void 완료처리_반복일정다음반복일에는다시완료() {
        Todo todo = new Todo("테스트", "테스트 내용", null);
        ReflectionTestUtils.setField(todo, "repeatDays", "MONDAY");
        ReflectionTestUtils.setField(todo, "lastCompletedDate", LocalDate.of(2026, 12, 7));

        // 지난주 월요일에 완료 → 이번 주 월요일에 누르면 이번 주 완료
        todo.toggleCompleted(LocalDate.of(2026, 12, 14));

        assertThat(todo.getLastCompletedDate()).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void 완료처리_일회성일정은완료상태와완료날짜기록() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertThat(todo.isCompleted()).isTrue();
        assertThat(todo.getLastCompletedDate()).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    @Test
    void 완료처리_일회성일정은완료일과다른날짜에는당일완료아님() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertThat(todo.isCompleted()).isTrue();
        assertThat(todo.isCompletedOn(LocalDate.of(2026, 12, 8))).isFalse();
    }

    @Test
    void 완료처리_일회성일정되돌리면완료날짜초기화() {
        Todo todo = new Todo("테스트", "테스트 내용", LocalDate.now());

        todo.toggleCompleted(LocalDate.of(2026, 12, 7));
        todo.toggleCompleted(LocalDate.of(2026, 12, 7));

        assertThat(todo.isCompleted()).isFalse();
        assertThat(todo.getLastCompletedDate()).isNull();
        assertThat(todo.isCompletedOn(LocalDate.of(2026, 12, 7))).isFalse();
    }

    @Test
    void 중요도_기본값은_보통이다() {
        Todo todo = new Todo("테스트", "테스트 내용",
                LocalDate.of(2026, 12, 31));

        assertThat(todo.getPriority()).isEqualTo(Priority.NORMAL);
    }

    @Test
    void 일정_생성시_지정한_중요도가_저장된다() {
        Todo todo = new Todo("테스트", "테스트 내용",
                LocalDate.of(2026, 12, 31),
                null, null, Priority.HIGH);

        assertThat(todo.getPriority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void 일정_수정시_중요도를_변경할_수_있다() {
        Todo todo = new Todo("테스트", "테스트 내용",
                LocalDate.of(2026, 12, 31),
                null, null, Priority.HIGH);

        todo.update("테스트", "테스트 내용",
                LocalDate.of(2026, 12, 31),
                null, null, Priority.LOW);

        assertThat(todo.getPriority()).isEqualTo(Priority.LOW);
    }

    @Test
    void 마감분류_날짜별분류() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일

        assertThat(new Todo("테스트", "내용", LocalDate.of(2026, 12, 9)).getDueCategory(today))
                .isEqualTo(DueCategory.OVERDUE);
        assertThat(new Todo("테스트", "내용", LocalDate.of(2026, 12, 10)).getDueCategory(today))
                .isEqualTo(DueCategory.TODAY);
        assertThat(new Todo("테스트", "내용", LocalDate.of(2026, 12, 11)).getDueCategory(today))
                .isEqualTo(DueCategory.TOMORROW);
        assertThat(new Todo("테스트", "내용", LocalDate.of(2026, 12, 13)).getDueCategory(today))
                .isEqualTo(DueCategory.THIS_WEEK); // 일요일까지 이번 주
        assertThat(new Todo("테스트", "내용", LocalDate.of(2026, 12, 14)).getDueCategory(today))
                .isEqualTo(DueCategory.LATER); // 다음 주 월요일은 나중에
    }

    @Test
    void 마감분류_일요일이면다음날은내일() {
        LocalDate sunday = LocalDate.of(2026, 12, 13);
        Todo todo = new Todo("테스트", "내용", LocalDate.of(2026, 12, 14));

        assertThat(todo.getDueCategory(sunday)).isEqualTo(DueCategory.TOMORROW);
    }

    @Test
    void 마감분류_완료한일회성일정은라벨없음() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        Todo todo = new Todo("테스트", "내용", today);

        todo.toggleCompleted(today);

        assertThat(todo.getDueCategory(today)).isNull();
    }

    @Test
    void 다음마감일_반복일정은오늘이반복요일이면오늘() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo todo = new Todo("테스트", "내용", null, "MONDAY,THURSDAY", null);

        assertThat(todo.getNextDueDate(today)).isEqualTo(today);
        assertThat(todo.getDueCategory(today)).isEqualTo(DueCategory.TODAY);
    }

    @Test
    void 다음마감일_반복일정은다음반복요일() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo todo = new Todo("테스트", "내용", null, "MONDAY", null);

        assertThat(todo.getNextDueDate(today)).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(todo.getDueCategory(today)).isEqualTo(DueCategory.LATER);
    }

    @Test
    void 마감분류_반복일정오늘완료하면라벨없음() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo todo = new Todo("테스트", "내용", null, "THURSDAY", null);

        todo.toggleCompleted(today);

        assertThat(todo.getDueCategory(today)).isNull();
    }

    @Test
    void 다음마감일_다음반복일이종료일이후면없음() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo todo = new Todo("테스트", "내용", null, "MONDAY", LocalDate.of(2026, 12, 11));

        assertThat(todo.getNextDueDate(today)).isNull();
        assertThat(todo.getDueCategory(today)).isNull();
    }

    @Test
    void 다음마감일_반복종료일당일은포함하고지나면없음() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo endsToday = new Todo("테스트", "내용", null, "THURSDAY", today);
        Todo ended = new Todo("테스트", "내용", null, "THURSDAY", today.minusDays(1));

        assertThat(endsToday.getNextDueDate(today)).isEqualTo(today);
        assertThat(endsToday.getDueCategory(today)).isEqualTo(DueCategory.TODAY);

        assertThat(ended.getNextDueDate(today)).isNull();
        assertThat(ended.getDueCategory(today)).isNull();
    }

    @Test
    void 마감분류_완료되돌리면라벨다시표시() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        Todo once = new Todo("테스트", "내용", today);
        Todo repeat = new Todo("테스트", "내용", null, "THURSDAY", null);

        once.toggleCompleted(today);
        repeat.toggleCompleted(today);

        assertThat(once.getDueCategory(today)).isNull();
        assertThat(repeat.getDueCategory(today)).isNull();

        once.toggleCompleted(today);
        repeat.toggleCompleted(today);

        assertThat(once.getDueCategory(today)).isEqualTo(DueCategory.TODAY);
        assertThat(repeat.getDueCategory(today)).isEqualTo(DueCategory.TODAY);
    }

    @Test
    void 마감분류_완료한반복일정은다음날다시분류() {
        LocalDate today = LocalDate.of(2026, 12, 10); // 목요일
        LocalDate tomorrow = today.plusDays(1); // 금요일
        Todo todo = new Todo("테스트", "내용", null, "THURSDAY,FRIDAY", null);

        todo.toggleCompleted(today);

        assertThat(todo.getDueCategory(today)).isNull();
        assertThat(todo.getNextDueDate(tomorrow)).isEqualTo(tomorrow);
        assertThat(todo.getDueCategory(tomorrow)).isEqualTo(DueCategory.TODAY);
    }

    // 12/1 10:00에 마지막으로 수정된 미완료 일회성 할 일
    private Todo createNeglectedTodo() {
        Todo todo = new Todo("방치 테스트", "내용", LocalDate.of(2026, 12, 31));
        ReflectionTestUtils.setField(todo, "updatedAt", LocalDateTime.of(2026, 12, 1, 10, 0));
        return todo;
    }

}
