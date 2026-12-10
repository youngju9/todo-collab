package com.todo.entity;

public enum DueCategory {
    OVERDUE("기한 지남"),
    TODAY("오늘"),
    TOMORROW("내일"),
    THIS_WEEK("이번 주"),
    LATER("나중에");

    private final String label; // 화면에 보여줄 한글 이름

    DueCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
