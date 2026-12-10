package com.todo.service;

import java.util.List;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.todo.repository.TodoRepository;
import com.todo.dto.NeglectAlert;
import com.todo.dto.TodoCreateRequest;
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

    // 오늘 보여줄 방치 알림 목록 (보여준 알림 일수는 바로 저장)
    @Transactional
    public List<NeglectAlert> getNeglectAlerts(LocalDate today) {
        List<NeglectAlert> alerts = new ArrayList<>();

        for (Todo todo : todoRepository.findAll()) {
            Integer alertDay = todo.getNeglectAlertDay(today);

            if (alertDay != null) {
                alerts.add(new NeglectAlert(todo.getId(), todo.getTitle(), alertDay));
                todoRepository.updateNotifiedDay(todo.getId(), alertDay);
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
}
