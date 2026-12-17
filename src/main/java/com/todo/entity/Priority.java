package com.todo.entity;

public enum Priority {
    // 선언 순서가 추천 일정의 중요도 정렬 순서와 일치해야 함
    HIGH("높음"),
    NORMAL("보통"),
    LOW("낮음");

    private final String label;

    Priority(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
