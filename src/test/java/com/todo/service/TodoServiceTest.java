package com.todo.service;

import com.todo.dto.TodoCreateRequest;
import com.todo.entity.Todo;
import com.todo.exception.TodoNotFoundException;
import com.todo.repository.TodoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.todo.dto.TodoUpdateRequest;
import java.time.LocalDateTime;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class TodoServiceTest {

    @Autowired
    private TodoService todoService;

    @Autowired
    private TodoRepository todoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createTodo_할일등록성공() {
        // given: 등록할 데이터 준비
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle("Spring Boot 공부하기");
        request.setContent("Todo 등록 기능 테스트");
        request.setDueDate(LocalDate.of(2026, 11, 25));

        // when: 할 일 등록
        todoService.createTodo(request);

        // then: DB 저장 결과 검증
        List<Todo> todos = todoRepository.findAll();

        assertThat(todos).hasSize(1);
        assertThat(todos.get(0).getTitle()).isEqualTo("Spring Boot 공부하기");
        assertThat(todos.get(0).getContent()).isEqualTo("Todo 등록 기능 테스트");
        assertThat(todos.get(0).getDueDate()).isEqualTo(LocalDate.of(2026, 11, 25));
        assertThat(todos.get(0).isCompleted()).isFalse();
    }

    @Test
    void getTodos_빈목록조회() {
        // given: 아무것도 등록하지 않은 상태

        // when: 목록 조회
        List<Todo> todos = todoService.getTodos();

        // then: 빈 목록이 반환됨
        assertThat(todos).isEmpty();
    }

    @Test
    void getTodos_목록조회성공() {
        // given: 할 일 2개 등록
        todoService.createTodo(createRequest("첫 번째 할 일"));
        todoService.createTodo(createRequest("두 번째 할 일"));

        // when: 목록 조회
        List<Todo> todos = todoService.getTodos();

        // then: 등록한 2개가 모두 조회됨
        assertThat(todos).hasSize(2);
    }

    @Test
    void getTodos_최신등록순정렬() throws InterruptedException {
        // given: 할 일을 시간 차이를 두고 순서대로 등록
        todoService.createTodo(createRequest("먼저 등록한 할 일"));
        Thread.sleep(10);
        todoService.createTodo(createRequest("나중에 등록한 할 일"));

        // when: 목록 조회
        List<Todo> todos = todoService.getTodos();

        // then: 나중에 등록한 할 일이 첫 번째로 옴
        assertThat(todos.get(0).getTitle()).isEqualTo("나중에 등록한 할 일");
        assertThat(todos.get(1).getTitle()).isEqualTo("먼저 등록한 할 일");
    }

    @Test
    void deleteTodo_삭제성공() {
        // given: 할 일 2개 등록 후 삭제할 할 일의 id 찾기
        todoService.createTodo(createRequest("삭제할 일"));
        todoService.createTodo(createRequest("남을 일"));
        Long deleteId = todoService.getTodos().stream()
                .filter(todo -> todo.getTitle().equals("삭제할 일"))
                .findFirst()
                .orElseThrow()
                .getId();

        // when: 할 일 삭제
        todoService.deleteTodo(deleteId);

        // then: 삭제한 할 일은 없고 나머지 1개만 남음
        List<Todo> todos = todoService.getTodos();
        assertThat(todos).hasSize(1);
        assertThat(todos.get(0).getTitle()).isEqualTo("남을 일");
    }

    @Test
    void deleteTodo_없는할일삭제시예외() {
        // given: 존재하지 않는 id
        Long notExistId = Long.MAX_VALUE;

        // when & then: 삭제하면 예외 발생
        assertThatThrownBy(() -> todoService.deleteTodo(notExistId))
                .isInstanceOf(TodoNotFoundException.class)
                .hasMessageContaining("존재하지 않는 할 일입니다.");
    }

    @Test
    void getTodo_상세조회성공() {
        // given: 조회할 할 일 등록
        todoService.createTodo(createRequest("상세 조회 테스트"));
        Todo savedTodo = todoRepository.findAll().get(0);

        // when: ID를 기준으로 상세 조회
        Todo todo = todoService.getTodo(savedTodo.getId());

        // then: 조회한 할 일의 정보 검증
        assertThat(todo.getId()).isEqualTo(savedTodo.getId());
        assertThat(todo.getTitle()).isEqualTo("상세 조회 테스트");
        assertThat(todo.getContent()).isEqualTo("테스트 내용");
        assertThat(todo.getDueDate()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(todo.isCompleted()).isFalse();
        assertThat(todo.getCreatedAt()).isNotNull();
        assertThat(todo.getUpdatedAt()).isNotNull();
    }

    @Test
    void getTodo_존재하지않는할일조회() {
        // given: 존재하지 않는 할 일 ID
        Long id = Long.MAX_VALUE;

        // when & then: 상세 조회 시 예외 발생 검증
        assertThatThrownBy(() -> todoService.getTodo(id))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessage("존재하지 않는 할 일입니다.");
    }

    @Test
    void updateTodo_수정성공() throws InterruptedException {
        // given: 수정할 할 일 등록
        todoService.createTodo(createRequest("수정 전 제목"));
        entityManager.flush();
        entityManager.clear();

        Todo savedTodo = todoRepository.findAll().get(0);

        Long id = savedTodo.getId();
        LocalDateTime createdAt = savedTodo.getCreatedAt();
        LocalDateTime updatedAt = savedTodo.getUpdatedAt();
        boolean completed = savedTodo.isCompleted();

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("수정 후 제목");
        request.setContent("수정 후 내용");
        request.setDueDate(LocalDate.of(2026, 12, 5));

        // when: 할 일 수정
        Thread.sleep(10);
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: DB에 저장된 수정 결과 검증
        Todo updatedTodo = todoService.getTodo(id);

        assertThat(updatedTodo.getId()).isEqualTo(id);
        assertThat(updatedTodo.getTitle()).isEqualTo("수정 후 제목");
        assertThat(updatedTodo.getContent()).isEqualTo("수정 후 내용");
        assertThat(updatedTodo.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(updatedTodo.isCompleted()).isEqualTo(completed);
        assertThat(updatedTodo.getCreatedAt()).isEqualTo(createdAt);
        assertThat(updatedTodo.getUpdatedAt()).isAfter(updatedAt);
    }

    @Test
    void updateTodo_존재하지않는할일수정() {
        // given: 존재하지 않는 할 일 ID 및 수정 데이터
        Long id = Long.MAX_VALUE;

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("수정할 제목");
        request.setContent("수정할 내용");
        request.setDueDate(LocalDate.of(2026, 12, 5));

        // when & then: 수정 시 예외 발생 검증
        assertThatThrownBy(() -> todoService.updateTodo(id, request))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessage("존재하지 않는 할 일입니다.");
    }

    @Test
    void toggleTodo_미완료에서완료로변경() {
        // given: 진행 중인 할 일 등록
        todoService.createTodo(createRequest("완료할 일"));
        entityManager.flush();
        entityManager.clear();

        Long id = todoRepository.findAll().get(0).getId();

        // when: 완료 상태 변경
        todoService.toggleTodo(id);

        entityManager.flush();
        entityManager.clear();

        // then: DB에 완료 상태로 저장됨
        Todo toggledTodo = todoService.getTodo(id);
        assertThat(toggledTodo.isCompleted()).isTrue();
    }

    @Test
    void toggleTodo_완료에서미완료로변경() {
        // given: 할 일 등록 후 완료 상태로 변경
        todoService.createTodo(createRequest("되돌릴 일"));
        entityManager.flush();
        entityManager.clear();

        Long id = todoRepository.findAll().get(0).getId();

        todoService.toggleTodo(id);
        entityManager.flush();
        entityManager.clear();

        // when: 한 번 더 상태 변경
        todoService.toggleTodo(id);

        entityManager.flush();
        entityManager.clear();

        // then: DB에 다시 진행 중 상태로 저장됨
        Todo toggledTodo = todoService.getTodo(id);
        assertThat(toggledTodo.isCompleted()).isFalse();
    }

    @Test
    void toggleTodo_존재하지않는할일() {
        // given: 존재하지 않는 할 일 ID
        Long id = Long.MAX_VALUE;

        // when & then: 상태 변경 시 예외 발생 검증
        assertThatThrownBy(() -> todoService.toggleTodo(id))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessage("존재하지 않는 할 일입니다.");
    }

    @Test
    void updateNotifiedDay_알림일수변경시수정일유지() throws InterruptedException {
        // given: 할 일 등록 후 DB에 저장된 수정일 확인
        todoService.createTodo(createRequest("방치된 할 일"));
        entityManager.flush();
        entityManager.clear();

        Todo savedTodo = todoRepository.findAll().get(0);

        Long id = savedTodo.getId();
        LocalDateTime updatedAt = savedTodo.getUpdatedAt();

        // when: 시간 차이를 두고 방치 알림 일수 저장
        Thread.sleep(10);
        todoService.updateNotifiedDay(id, 7);

        entityManager.flush();
        entityManager.clear();

        // then: 알림 일수는 바뀌고 수정일은 그대로 유지됨
        Todo notifiedTodo = todoService.getTodo(id);
        assertThat(notifiedTodo.getNotifiedDay()).isEqualTo(7);
        assertThat(notifiedTodo.getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void updateNotifiedDay_존재하지않는할일() {
        // given: 존재하지 않는 할 일 ID
        Long id = Long.MAX_VALUE;

        // when & then: 알림 일수 저장 시 예외 발생 검증
        assertThatThrownBy(() -> todoService.updateNotifiedDay(id, 7))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessage("존재하지 않는 할 일입니다.");
    }

    // 테스트용 등록 요청 데이터를 만드는 도우미 메서드
    private TodoCreateRequest createRequest(String title) {
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle(title);
        request.setContent("테스트 내용");
        request.setDueDate(LocalDate.of(2026, 11, 30));
        return request;
    }
}
