package com.todo.dto;

import java.time.LocalDate;

import com.todo.entity.Priority;
import org.springframework.format.annotation.DateTimeFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TodoUpdateRequest {

    @NotBlank(message = "제목을 입력해 주세요.")
    private String title;

    private String content;

    @NotNull(message = "중요도를 선택해 주세요.")
    private Priority priority = Priority.NORMAL;


    @NotBlank(message = "일정 유형을 선택해 주세요.")
    @Pattern(regexp = "once|repeat", message = "올바른 일정 유형을 선택해 주세요.")
    private String scheduleType = "once";

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueDate;

    @Pattern(
        regexp = "^(MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY)(,(MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY))*$|^$",
        message = "올바른 반복 요일을 선택해 주세요."
    )
    private String repeatDays;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate repeatEndDate;

    @AssertTrue(message = "일회성 일정은 마감일을 선택해 주세요.")
    public boolean isDueDateValid() {
        return !"once".equals(scheduleType) || dueDate != null;
    }

    @AssertTrue(message = "반복 요일을 하나 이상 선택해 주세요.")
    public boolean isRepeatDaysValid() {
        return !"repeat".equals(scheduleType)
                || (repeatDays != null && !repeatDays.isBlank());
    }
}
