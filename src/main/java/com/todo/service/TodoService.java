package com.todo.service;

import java.util.List;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.todo.repository.TodoRepository;
import com.todo.dto.NeglectAlert;
import com.todo.dto.TodoCreateRequest;
import com.todo.entity.Priority;
import com.todo.entity.Todo;
import com.todo.exception.TodoNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import com.todo.dto.TodoUpdateRequest;

@Service
@RequiredArgsConstructor
public class TodoService {

    private final TodoRepository todoRepository;


    public void createTodo(TodoCreateRequest request) {
        boolean isRepeat = "repeat".equals(request.getScheduleType());

        Todo todo = new Todo(
            request.getTitle(),
            request.getContent(),
            isRepeat ? null : request.getDueDate(),
            isRepeat ? normalizeRepeatDays(request.getRepeatDays()) : null,
            isRepeat ? request.getRepeatEndDate() : null,
            request.getPriority()
        );

        todoRepository.save(todo);
    }

    public List<Todo> getTodos() {
        return todoRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    // 상태별 필터 (active = 미완료, done = 완료, sleeping = 잠든 일정, 그 외 = 전체)
    public List<Todo> getTodosByStatus(String status, LocalDate today) {
        List<Todo> todos = getTodos();

        return switch (status) {
            case "active" -> todos.stream()
                    .filter(todo -> !isDoneOn(todo, today) && !todo.isSleeping(today))
                    .toList();
            case "done" -> todos.stream()
                    .filter(todo -> isDoneOn(todo, today))
                    .toList();
            case "sleeping" -> todos.stream()
                    .filter(todo -> todo.isSleeping(today))
                    .toList();
            default -> todos;
        };
    }

    // 완료 여부 (목록·상세 화면과 같은 기준)
    private boolean isDoneOn(Todo todo, LocalDate today) {
        return todo.isRepeating() ? todo.isCompletedOn(today) : todo.isCompleted();
    }

    public void deleteTodo(Long id) {
        Todo todo = getTodo(id);
        todoRepository.delete(todo);
    }

    public Todo getTodo(Long id) {
        return todoRepository.findById(id)
            .orElseThrow(() -> new TodoNotFoundException("존재하지 않는 할 일입니다."));
    }

    @Transactional
    public void updateTodo(Long id, TodoUpdateRequest request) {
        Todo todo = getTodo(id);
        boolean isRepeat = "repeat".equals(request.getScheduleType());

        todo.update(
            request.getTitle(),
            request.getContent(),
            isRepeat ? null : request.getDueDate(),
            isRepeat ? normalizeRepeatDays(request.getRepeatDays()) : null,
            isRepeat ? request.getRepeatEndDate() : null,
            request.getPriority()
        );
    }

    @Transactional
    public void toggleTodo(Long id, LocalDate today) {
        Todo todo = getTodo(id);
        todo.toggleCompleted(today);
    }

    @Transactional
    public void updateNotifiedDay(Long id, Integer notifiedDay) {
        getTodo(id);
        todoRepository.updateNotifiedDay(id, notifiedDay);
    }

    // 화면에 표시된 방치 알림 일수 저장 (지금 계산한 알림 일수와 같을 때만 저장)
    @Transactional
    public void saveShownNeglectAlert(Long id, Integer day, LocalDate today) {
        Integer alertDay = getTodo(id).getNeglectAlertDay(today);

        if (alertDay != null && alertDay.equals(day)) {
            updateNotifiedDay(id, alertDay);
        }
    }

    // 오늘 보여줄 방치 알림 목록 (조회만 하고, 저장은 화면에 표시된 뒤 따로 요청)
    public List<NeglectAlert> getNeglectAlerts(LocalDate today) {
        List<NeglectAlert> alerts = new ArrayList<>();

        for (Todo todo : todoRepository.findAll()) {
            Integer alertDay = todo.getNeglectAlertDay(today);

            if (alertDay != null) {
                alerts.add(new NeglectAlert(todo.getId(), todo.getTitle(), alertDay));
            }
        }

        return alerts;
    }

    // 반복 요일 저장 형식 정규화
    private String normalizeRepeatDays(String repeatDays) {
        if (repeatDays == null || repeatDays.isBlank()) {
            return null;
        }

        return Arrays.stream(repeatDays.split(","))
                .map(DayOfWeek::valueOf)
                .distinct()
                .sorted()
                .map(DayOfWeek::name)
                .collect(Collectors.joining(","));
    }

    // 오늘의 미완료 추천 일정 여부 판단
    private boolean isRecommendedToday(Todo todo, LocalDate today) {
        if (todo.isSleeping(today) || todo.isCompletedOn(today)) {
            return false;
        }

        if (todo.isRepeating()) {
            return todo.isRepeatDay(today);
        }

        if (todo.isCompleted() || todo.getDueDate() == null) {
            return false;
        }

        if (!todo.getDueDate().isAfter(today)) {
            return true;
        }

        return todo.getPriority() == Priority.HIGH
                && !todo.getDueDate().isAfter(today.plusDays(7));
    }

    // 오늘의 미완료 추천 일정 조회 및 정렬
    public List<Todo> getRecommendedTodos(LocalDate today) {
        return getTodos().stream()
                .filter(todo -> isRecommendedToday(todo, today))
                .sorted(Comparator.comparing(Todo::getPriority)
                        .thenComparing(Todo::isRepeating)
                        .thenComparing(Todo::getDueDate,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Todo::getCreatedAt))
                .toList();
    }

    // 오늘 완료한 일정 조회
    public List<Todo> getCompletedTodayTodos(LocalDate today) {
        return getTodos().stream()
                .filter(todo -> todo.isCompletedOn(today))
                .toList();
    }
}
