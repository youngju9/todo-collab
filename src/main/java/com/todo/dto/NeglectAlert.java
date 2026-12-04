package com.todo.dto;

import lombok.Getter;

@Getter
public class NeglectAlert {

    private final Long id;       // 할 일 번호
    private final String title;  // 할 일 제목
    private final int day;       // 방치 알림 일수

    public NeglectAlert(Long id, String title, int day) {
        this.id = id;
        this.title = title;
        this.day = day;
    }

    // 7일째는 이어가기/그만두기를 고르는 알림
    public boolean isDecisionDay() {
        return day == 7;
    }
}
