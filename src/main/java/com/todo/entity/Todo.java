package com.todo.entity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import lombok.Getter;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

@Entity
@Getter
@NoArgsConstructor
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;          // 할 일 제목
    private String content;        // 할 일 내용
    private LocalDate dueDate;     // 마감일
    private boolean completed;     // 완료 여부
    private LocalDateTime createdAt; // 등록일
    private LocalDateTime updatedAt; // 수정일
    private String repeatDays;           // 반복 요일
    private LocalDate repeatEndDate;     // 반복 종료일
    private LocalDate lastCompletedDate; // 마지막 완료일 (반복·일회성 공통)
    private Integer notifiedDay;         // 마지막 방치 알림 일수

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority = Priority.NORMAL; // 중요도

    public Todo(String title, String content, LocalDate dueDate) {
        this(title, content, dueDate, null, null);
    }

    public Todo(String title, String content, LocalDate dueDate,
                String repeatDays, LocalDate repeatEndDate) {
        this(title, content, dueDate, repeatDays, repeatEndDate, Priority.NORMAL);
    }

    public Todo(String title, String content, LocalDate dueDate,
                String repeatDays, LocalDate repeatEndDate, Priority priority) {
        this.title = title;
        this.content = content;
        this.completed = false;
        this.priority = priority;

        if (repeatDays != null && !repeatDays.isBlank()) {
            this.dueDate = null;
            this.repeatDays = repeatDays;
            this.repeatEndDate = repeatEndDate;
        } else {
            this.dueDate = dueDate;
            this.repeatDays = null;
            this.repeatEndDate = null;
        }
    }

    public void update(String title, String content, LocalDate dueDate,
                       String repeatDays, LocalDate repeatEndDate, Priority priority) {
        boolean wasRepeating = isRepeating();
        boolean willBeRepeating = repeatDays != null && !repeatDays.isBlank();

        this.title = title;
        this.content = content;
        this.priority = priority;

        if (wasRepeating != willBeRepeating) {
            this.completed = false;
            this.lastCompletedDate = null;
        }

        if (willBeRepeating) {
            this.dueDate = null;
            this.repeatDays = repeatDays;
            this.repeatEndDate = repeatEndDate;
        } else {
            this.dueDate = dueDate;
            this.repeatDays = null;
            this.repeatEndDate = null;
        }

        this.notifiedDay = null;
    }

    public void toggleCompleted(LocalDate today) {
        if (isRepeating()) {
            // 반복: 오늘 완료했으면 되돌리기, 아니면 오늘 완료
            this.lastCompletedDate = isCompletedOn(today) ? null : today;
        } else {
            // 일회성: 완료 상태와 완료 날짜를 함께 변경
            this.completed = !this.completed;
            this.lastCompletedDate = this.completed ? today : null;
        }

        this.notifiedDay = null;
    }

    // 반복 일정 여부 판단
    public boolean isRepeating() {
        return repeatDays != null && !repeatDays.isBlank();
    }

    // 해당 날짜가 반복 일정에 포함되는지 판단
    public boolean isRepeatDay(LocalDate date) {
        if (!isRepeating()) {
            return false;
        }

        if (repeatEndDate != null && date.isAfter(repeatEndDate)) {
            return false;
        }

        return repeatDays.contains(date.getDayOfWeek().name());
    }

    // 화면 표시용 반복 요일 한글 변환
    public String getRepeatDaysLabel() {
        if (!isRepeating()) {
            return "";
        }

        return repeatDays
                .replace("MONDAY", "월")
                .replace("TUESDAY", "화")
                .replace("WEDNESDAY", "수")
                .replace("THURSDAY", "목")
                .replace("FRIDAY", "금")
                .replace("SATURDAY", "토")
                .replace("SUNDAY", "일")
                .replace(",", ", ");
    }

    // 해당 날짜에 완료했는지 판단 (반복·일회성 공통)
    public boolean isCompletedOn(LocalDate date) {
        return lastCompletedDate != null
                && lastCompletedDate.equals(date);
    }

    // 다음 마감일 (일회성: 마감일 / 반복: 오늘부터 가장 가까운 반복 요일, 없으면 null)
    public LocalDate getNextDueDate(LocalDate today) {
        if (!isRepeating()) {
            return dueDate;
        }

        for (int i = 0; i < 7; i++) {
            LocalDate date = today.plusDays(i);
            if (isRepeatDay(date)) {
                return date;
            }
        }

        return null;
    }

    // 마감 기준 자동 분류 (완료했거나 마감일이 없으면 null)
    public DueCategory getDueCategory(LocalDate today) {
        boolean done = isRepeating() ? isCompletedOn(today) : completed;
        if (done) {
            return null;
        }

        LocalDate nextDueDate = getNextDueDate(today);
        if (nextDueDate == null) {
            return null;
        }

        LocalDate sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        if (nextDueDate.isBefore(today)) {
            return DueCategory.OVERDUE;
        }
        if (nextDueDate.equals(today)) {
            return DueCategory.TODAY;
        }
        if (nextDueDate.equals(today.plusDays(1))) {
            return DueCategory.TOMORROW;
        }
        if (!nextDueDate.isAfter(sunday)) {
            return DueCategory.THIS_WEEK;
        }
        return DueCategory.LATER;
    }

    // 방치 알림 대상 여부 판단 (미완료 + 일회성)
    public boolean isNeglectTarget() {
        return !completed && !isRepeating();
    }

    // 마지막 수정일부터 기준 날짜까지 지난 일수
    public long getNeglectedDays(LocalDate date) {
        if (updatedAt == null) {
            return 0;
        }

        return ChronoUnit.DAYS.between(updatedAt.toLocalDate(), date);
    }

    // 잠든 일정 여부 판단 (방치 15일째부터)
    public boolean isSleeping(LocalDate date) {
        return isNeglectTarget() && getNeglectedDays(date) > 14;
    }

    // 방치 알림을 보여주는 날 (2, 5, 7, 9, 12, 14일째)
    private static final int[] NEGLECT_ALERT_DAYS = {2, 5, 7, 9, 12, 14};

    // 지금 보여줄 방치 알림 일수 (보여줄 알림이 없으면 null)
    public Integer getNeglectAlertDay(LocalDate date) {
        if (!isNeglectTarget() || isSleeping(date)) {
            return null;
        }

        long neglectedDays = getNeglectedDays(date);
        Integer alertDay = null;

        for (int day : NEGLECT_ALERT_DAYS) {
            if (day <= neglectedDays) {
                alertDay = day;
            }
        }

        if (alertDay == null) {
            return null;
        }

        if (notifiedDay != null && notifiedDay >= alertDay) {
            return null;
        }

        return alertDay;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
