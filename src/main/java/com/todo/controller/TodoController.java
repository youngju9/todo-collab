package com.todo.controller;

import com.todo.dto.TodoCreateRequest;
import com.todo.service.TodoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;
import com.todo.entity.Todo;
import com.todo.dto.TodoUpdateRequest;

@Controller
@RequestMapping("/todos")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @GetMapping
    public String showTodoList(
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model) {
        LocalDate today = LocalDate.now();
        if (!List.of("all", "active", "done", "sleeping").contains(status)) {
            status = "all";
        }

        List<Todo> todos = todoService.getTodosByStatus(status, today);
        model.addAttribute("todos", todos);
        model.addAttribute("today", today);
        model.addAttribute("status", status);
        return "todos/list";
    }

    @GetMapping("/{id}")
    public String showTodoDetail(
            @PathVariable("id") Long id,
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model) {
        Todo todo = todoService.getTodo(id);
        model.addAttribute("todo", todo);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("from", from);
        model.addAttribute("status", status);
        return "todos/detail";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(
            @PathVariable("id") Long id,
            @RequestParam(value = "returnTo", defaultValue = "detail") String returnTo,
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model) {
        Todo todo = todoService.getTodo(id);

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle(todo.getTitle());
        request.setContent(todo.getContent());
        request.setScheduleType(todo.isRepeating() ? "repeat" : "once");
        request.setDueDate(todo.getDueDate());
        request.setRepeatDays(todo.getRepeatDays());
        request.setRepeatEndDate(todo.getRepeatEndDate());
        request.setPriority(todo.getPriority());

        model.addAttribute("todoId", id);
        model.addAttribute("todoUpdateRequest", request);
        model.addAttribute("returnTo", returnTo);
        model.addAttribute("from", from);
        model.addAttribute("status", status);

        return "todos/edit";
    }

    @GetMapping("/new")
    public String showCreateForm(
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model) {

        model.addAttribute("todoCreateRequest", new TodoCreateRequest());
        model.addAttribute("from", from);
        model.addAttribute("status", status);

        return "todos/new";
    }

    @GetMapping("/today")
    public String showTodayTodos(Model model) {
        LocalDate today = LocalDate.now();

        model.addAttribute("recommendedTodos",
                todoService.getRecommendedTodos(today));
        model.addAttribute("completedTodos",
                todoService.getCompletedTodayTodos(today));
        model.addAttribute("neglectAlerts", todoService.getNeglectAlerts(today));
        model.addAttribute("today", today);

        return "todos/today";
    }

    // 화면에 표시된 방치 알림 일수 저장
    @PostMapping("/{id}/notified")
    public ResponseEntity<Void> saveNotifiedDay(
            @PathVariable("id") Long id,
            @RequestParam("day") Integer day) {
        todoService.saveShownNeglectAlert(id, day, LocalDate.now());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/today/{id}/toggle")
    public String toggleTodayTodo(@PathVariable("id") Long id) {
        todoService.toggleTodo(id, LocalDate.now());
        return "redirect:/todos/today";
    }

    @PostMapping
    public String createTodo(
            @Valid @ModelAttribute("todoCreateRequest") TodoCreateRequest request,
            BindingResult bindingResult,
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("from", from);
            model.addAttribute("status", status);
            return "todos/new";
        }

        todoService.createTodo(request);

        if (from.equals("today")) {
            return "redirect:/todos/today";
        }

        redirectAttributes.addAttribute("status", "all");
        return "redirect:/todos";
    }

    @PostMapping("/{id}/edit")
    public String updateTodo(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("todoUpdateRequest") TodoUpdateRequest request,
            BindingResult bindingResult,
            @RequestParam(value = "returnTo", defaultValue = "detail") String returnTo,
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("todoId", id);
            model.addAttribute("returnTo", returnTo);
            model.addAttribute("from", from);
            model.addAttribute("status", status);
            return "todos/edit";
        }

        todoService.updateTodo(id, request);
        redirectAttributes.addAttribute("status", status);

        if (returnTo.equals("list")) {
            return "redirect:/todos";
        }

        redirectAttributes.addAttribute("from", from);
        return "redirect:/todos/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteTodo(
            @PathVariable("id") Long id,
            @RequestParam(value = "from", defaultValue = "list") String from,
            @RequestParam(value = "status", defaultValue = "all") String status,
            RedirectAttributes redirectAttributes) {
        todoService.deleteTodo(id);

        if (from.equals("today")) {
            return "redirect:/todos/today";
        }

        redirectAttributes.addAttribute("status", status);
        return "redirect:/todos";
    }

    @PostMapping("/{id}/toggle")
    public String toggleTodo(
            @PathVariable("id") Long id,
            @RequestParam(value = "status", defaultValue = "all") String status,
            RedirectAttributes redirectAttributes) {
        todoService.toggleTodo(id, LocalDate.now());
        redirectAttributes.addAttribute("status", status);
        return "redirect:/todos";
    }
}
