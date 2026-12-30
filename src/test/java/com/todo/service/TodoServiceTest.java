package com.todo.service;

import com.todo.dto.NeglectAlert;
import com.todo.dto.TodoCreateRequest;
import com.todo.entity.Priority;
import com.todo.entity.Todo;
import com.todo.exception.TodoNotFoundException;
import com.todo.repository.TodoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.util.ReflectionTestUtils;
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
        todoService.toggleTodo(id, LocalDate.now());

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

        todoService.toggleTodo(id, LocalDate.now());
        entityManager.flush();
        entityManager.clear();

        // when: 한 번 더 상태 변경
        todoService.toggleTodo(id, LocalDate.now());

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
        assertThatThrownBy(() -> todoService.toggleTodo(id, LocalDate.now()))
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

    @Test
    void createTodo_반복일정등록및요일정규화() {
        // given: 반복 일정 등록 데이터 준비
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle("반복 일정");
        request.setScheduleType("repeat");
        request.setRepeatDays("FRIDAY,MONDAY,FRIDAY,WEDNESDAY");
        request.setRepeatEndDate(LocalDate.of(2026, 12, 31));

        // when: 반복 일정 등록
        todoService.createTodo(request);

        entityManager.flush();
        entityManager.clear();

        // then: 반복 일정 정보 및 요일 정규화 검증
        Todo todo = todoRepository.findAll().get(0);

        assertThat(todo.isRepeating()).isTrue();
        assertThat(todo.getDueDate()).isNull();
        assertThat(todo.getRepeatDays()).isEqualTo("MONDAY,WEDNESDAY,FRIDAY");
        assertThat(todo.getRepeatEndDate()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(todo.isCompleted()).isFalse();
    }

    @Test
    void updateTodo_일회성에서반복일정으로변경() {
        // given: 일회성 일정 등록 및 완료 처리
        todoService.createTodo(createRequest("일회성 일정"));
        Long id = todoRepository.findAll().get(0).getId();
        todoService.toggleTodo(id, LocalDate.now());

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("반복 일정");
        request.setScheduleType("repeat");
        request.setRepeatDays("MONDAY,FRIDAY");

        // when: 반복 일정으로 변경
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: 일정 유형 변경 및 기존 상태 초기화 검증
        Todo todo = todoService.getTodo(id);

        assertThat(todo.isRepeating()).isTrue();
        assertThat(todo.getDueDate()).isNull();
        assertThat(todo.getRepeatDays()).isEqualTo("MONDAY,FRIDAY");
        assertThat(todo.getRepeatEndDate()).isNull();
        assertThat(todo.isCompleted()).isFalse();
        assertThat(todo.getLastCompletedDate()).isNull();
    }

    @Test
    void updateTodo_반복에서일회성일정으로변경() {
        // given: 반복 일정 등록
        TodoCreateRequest createRequest = new TodoCreateRequest();
        createRequest.setTitle("반복 일정");
        createRequest.setScheduleType("repeat");
        createRequest.setRepeatDays("MONDAY");
        createRequest.setRepeatEndDate(LocalDate.of(2026, 12, 31));

        todoService.createTodo(createRequest);

        Todo savedTodo = todoRepository.findAll().get(0);
        Long id = savedTodo.getId();

        ReflectionTestUtils.setField(
                savedTodo, "lastCompletedDate", LocalDate.of(2026, 12, 7)
        );

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("일회성 일정");
        request.setScheduleType("once");
        request.setDueDate(LocalDate.of(2026, 12, 10));

        // when: 일회성 일정으로 변경
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: 반복 관련 필드 초기화 검증
        Todo todo = todoService.getTodo(id);

        assertThat(todo.isRepeating()).isFalse();
        assertThat(todo.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(todo.getRepeatDays()).isNull();
        assertThat(todo.getRepeatEndDate()).isNull();
        assertThat(todo.getLastCompletedDate()).isNull();
        assertThat(todo.isCompleted()).isFalse();
    }

    @Test
    void updateTodo_반복일정수정시완료기록유지() {
        // given: 완료 기록이 있는 반복 일정 준비
        TodoCreateRequest createRequest = new TodoCreateRequest();
        createRequest.setTitle("반복 일정");
        createRequest.setScheduleType("repeat");
        createRequest.setRepeatDays("MONDAY");

        todoService.createTodo(createRequest);

        Todo savedTodo = todoRepository.findAll().get(0);
        Long id = savedTodo.getId();
        LocalDate completedDate = LocalDate.of(2026, 12, 7);

        ReflectionTestUtils.setField(savedTodo, "lastCompletedDate", completedDate);

        entityManager.flush();
        entityManager.clear();

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("수정한 반복 일정");
        request.setScheduleType("repeat");
        request.setRepeatDays("MONDAY");

        // when: 반복 일정 유지 상태에서 제목 수정
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: 기존 반복 일정 완료 기록 유지 검증
        Todo todo = todoService.getTodo(id);

        assertThat(todo.getTitle()).isEqualTo("수정한 반복 일정");
        assertThat(todo.isRepeating()).isTrue();
        assertThat(todo.getLastCompletedDate()).isEqualTo(completedDate);
    }

    @Test
    void updateTodo_수정시방치알림기록초기화() {
        // given: 방치 알림 기록이 있는 일회성 일정 준비
        todoService.createTodo(createRequest("수정할 일정"));
        Long id = todoRepository.findAll().get(0).getId();

        entityManager.flush();
        todoService.updateNotifiedDay(id, 7);
        entityManager.clear();

        assertThat(todoService.getTodo(id).getNotifiedDay()).isEqualTo(7);

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("수정한 일정");
        request.setScheduleType("once");
        request.setDueDate(LocalDate.of(2026, 12, 10));

        // when: 할 일 수정
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: 방치 알림 기록 초기화 검증
        Todo todo = todoService.getTodo(id);

        assertThat(todo.getNotifiedDay()).isNull();
    }

    @Test
    void updateTodo_일회성일정수정시완료기록유지() {
        // given: 일회성 일정 등록 후 완료 처리
        todoService.createTodo(createRequest("완료한 일정"));
        Long id = todoRepository.findAll().get(0).getId();
        LocalDate completedDate = LocalDate.of(2026, 12, 7);
        todoService.toggleTodo(id, completedDate);

        entityManager.flush();
        entityManager.clear();

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("수정한 일정");
        request.setScheduleType("once");
        request.setDueDate(LocalDate.of(2026, 12, 10));

        // when: 일회성 유지 상태에서 제목 수정
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then: 완료 상태와 완료 날짜가 그대로 유지됨
        Todo todo = todoService.getTodo(id);

        assertThat(todo.getTitle()).isEqualTo("수정한 일정");
        assertThat(todo.isCompleted()).isTrue();
        assertThat(todo.getLastCompletedDate()).isEqualTo(completedDate);
    }

    @Test
    void getNeglectAlerts_방치알림조회시알림일수저장안함() throws InterruptedException {
        // given: 방치 알림 대상인 일회성 할 일 등록 후 DB에 저장된 수정일 확인
        todoService.createTodo(createRequest("방치된 일정"));
        entityManager.flush();
        entityManager.clear();

        Todo savedTodo = todoRepository.findAll().get(0);
        Long id = savedTodo.getId();
        LocalDateTime updatedAt = savedTodo.getUpdatedAt();
        LocalDate sevenDaysLater = LocalDate.now().plusDays(7);

        // when: 시간 차이를 두고 7일 뒤 방치 알림 조회
        Thread.sleep(10);
        List<NeglectAlert> alerts = todoService.getNeglectAlerts(sevenDaysLater);

        entityManager.flush();
        entityManager.clear();

        // then: 7일째 결정 알림 1개 + 알림 일수 저장 안 함 + 수정일 유지
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).getId()).isEqualTo(id);
        assertThat(alerts.get(0).getDay()).isEqualTo(7);
        assertThat(alerts.get(0).isDecisionDay()).isTrue();

        Todo notifiedTodo = todoService.getTodo(id);
        assertThat(notifiedTodo.getNotifiedDay()).isNull();
        assertThat(notifiedTodo.getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void getNeglectAlerts_저장한알림은다시조회되지않음() {
        // given: 방치 알림 대상인 일회성 할 일 등록
        todoService.createTodo(createRequest("방치된 일정"));
        LocalDate sevenDaysLater = LocalDate.now().plusDays(7);

        entityManager.flush();
        entityManager.clear();

        // when: 저장 없이 두 번 조회한 뒤, 알림 일수를 저장하고 다시 조회
        List<NeglectAlert> firstAlerts = todoService.getNeglectAlerts(sevenDaysLater);
        List<NeglectAlert> secondAlerts = todoService.getNeglectAlerts(sevenDaysLater);

        todoService.updateNotifiedDay(firstAlerts.get(0).getId(), firstAlerts.get(0).getDay());
        List<NeglectAlert> alertsAfterSave = todoService.getNeglectAlerts(sevenDaysLater);

        // then: 저장 전에는 계속 조회되고, 저장한 뒤에는 조회되지 않음
        assertThat(firstAlerts).hasSize(1);
        assertThat(firstAlerts.get(0).getDay()).isEqualTo(7);
        assertThat(secondAlerts).hasSize(1);
        assertThat(alertsAfterSave).isEmpty();
    }

    @Test
    void saveShownNeglectAlert_알림일수가일치하면저장() {
        // given: 방치 알림 대상인 일회성 할 일 등록
        todoService.createTodo(createRequest("방치된 일정"));
        Long id = todoRepository.findAll().get(0).getId();

        // when: 7일째에 7일째 알림 저장 요청
        todoService.saveShownNeglectAlert(id, 7, LocalDate.now().plusDays(7));
        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(todoService.getTodo(id).getNotifiedDay()).isEqualTo(7);
    }

    @Test
    void saveShownNeglectAlert_알림일수가다르면저장안함() {
        // given: 방치 알림 대상인 일회성 할 일 등록
        todoService.createTodo(createRequest("방치된 일정"));
        Long id = todoRepository.findAll().get(0).getId();

        // when: 7일째에 5일째 알림 저장 요청 / 방금 수정된 상태(0일째)에서 7일째 알림 저장 요청
        todoService.saveShownNeglectAlert(id, 5, LocalDate.now().plusDays(7));
        todoService.saveShownNeglectAlert(id, 7, LocalDate.now());
        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(todoService.getTodo(id).getNotifiedDay()).isNull();
    }

    @Test
    void saveShownNeglectAlert_완료한일정은저장안함() {
        // given: 완료한 일회성 할 일
        todoService.createTodo(createRequest("완료한 일정"));
        Long id = todoRepository.findAll().get(0).getId();
        todoService.toggleTodo(id, LocalDate.now());

        // when: 7일째 알림 저장 요청
        todoService.saveShownNeglectAlert(id, 7, LocalDate.now().plusDays(7));
        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(todoService.getTodo(id).getNotifiedDay()).isNull();
    }

    @Test
    void createTodo_기본중요도는보통이다() {
        // given & when
        todoService.createTodo(createRequest("기본 중요도 일정"));

        entityManager.flush();
        entityManager.clear();

        // then
        Todo todo = todoRepository.findAll().get(0);

        assertThat(todo.getPriority()).isEqualTo(Priority.NORMAL);
    }

    @Test
    void createTodo_일회성일정중요도저장() {
        // given
        TodoCreateRequest request = createRequest("일회성 일정");
        request.setPriority(Priority.HIGH);

        // when
        todoService.createTodo(request);

        entityManager.flush();
        entityManager.clear();

        // then
        Todo todo = todoRepository.findAll().get(0);

        assertThat(todo.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(todo.isRepeating()).isFalse();
    }

    @Test
    void createTodo_반복일정중요도저장() {
        // given
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle("반복 일정");
        request.setScheduleType("repeat");
        request.setRepeatDays("MONDAY");
        request.setPriority(Priority.LOW);

        // when
        todoService.createTodo(request);

        entityManager.flush();
        entityManager.clear();

        // then
        Todo todo = todoRepository.findAll().get(0);

        assertThat(todo.getPriority()).isEqualTo(Priority.LOW);
        assertThat(todo.isRepeating()).isTrue();
    }

    @Test
    void updateTodo_중요도변경시완료기록유지() {
        // given
        TodoCreateRequest createRequest = createRequest("완료한 일정");
        createRequest.setPriority(Priority.HIGH);

        todoService.createTodo(createRequest);

        Long id = todoRepository.findAll().get(0).getId();
        LocalDate completedDate = LocalDate.of(2026, 12, 7);

        todoService.toggleTodo(id, completedDate);

        entityManager.flush();
        entityManager.clear();

        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("완료한 일정");
        request.setContent("테스트 내용");
        request.setScheduleType("once");
        request.setDueDate(LocalDate.of(2026, 11, 30));
        request.setPriority(Priority.LOW);

        // when
        todoService.updateTodo(id, request);

        entityManager.flush();
        entityManager.clear();

        // then
        Todo todo = todoService.getTodo(id);

        assertThat(todo.getPriority()).isEqualTo(Priority.LOW);
        assertThat(todo.isCompleted()).isTrue();
        assertThat(todo.getLastCompletedDate()).isEqualTo(completedDate);
    }

    @Test
    void getRecommendedTodos_일회성일정추천조건검증() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        TodoCreateRequest overdue = createRequest("마감일 경과");
        overdue.setDueDate(today.minusDays(1));
        overdue.setPriority(Priority.LOW);
        todoService.createTodo(overdue);

        TodoCreateRequest dueToday = createRequest("오늘 마감");
        dueToday.setDueDate(today);
        todoService.createTodo(dueToday);

        TodoCreateRequest highWithin = createRequest("높음 7일 이내");
        highWithin.setDueDate(today.plusDays(7));
        highWithin.setPriority(Priority.HIGH);
        todoService.createTodo(highWithin);

        TodoCreateRequest highOutside = createRequest("높음 8일 이후");
        highOutside.setDueDate(today.plusDays(8));
        highOutside.setPriority(Priority.HIGH);
        todoService.createTodo(highOutside);

        TodoCreateRequest normalFuture = createRequest("보통 미래 일정");
        normalFuture.setDueDate(today.plusDays(1));
        todoService.createTodo(normalFuture);

        TodoCreateRequest lowFuture = createRequest("낮음 미래 일정");
        lowFuture.setDueDate(today.plusDays(1));
        lowFuture.setPriority(Priority.LOW);
        todoService.createTodo(lowFuture);

        entityManager.flush();
        entityManager.clear();

        // when
        List<Todo> recommended = todoService.getRecommendedTodos(today);

        // then
        assertThat(recommended)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "마감일 경과",
                        "오늘 마감",
                        "높음 7일 이내"
                );
    }

    @Test
    void getRecommendedTodos_반복일정추천조건검증() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        TodoCreateRequest repeatToday = createRequest("오늘 반복 일정");
        repeatToday.setScheduleType("repeat");
        repeatToday.setRepeatDays("THURSDAY");
        repeatToday.setPriority(Priority.LOW);
        todoService.createTodo(repeatToday);

        TodoCreateRequest repeatOtherDay = createRequest("다른 요일 반복 일정");
        repeatOtherDay.setScheduleType("repeat");
        repeatOtherDay.setRepeatDays("FRIDAY");
        todoService.createTodo(repeatOtherDay);

        TodoCreateRequest repeatExpired = createRequest("종료된 반복 일정");
        repeatExpired.setScheduleType("repeat");
        repeatExpired.setRepeatDays("THURSDAY");
        repeatExpired.setRepeatEndDate(today.minusDays(1));
        todoService.createTodo(repeatExpired);

        TodoCreateRequest repeatEndsToday = createRequest("오늘 종료되는 반복 일정");
        repeatEndsToday.setScheduleType("repeat");
        repeatEndsToday.setRepeatDays("THURSDAY");
        repeatEndsToday.setRepeatEndDate(today);
        todoService.createTodo(repeatEndsToday);

        entityManager.flush();
        entityManager.clear();

        // when
        List<Todo> recommended = todoService.getRecommendedTodos(today);

        // then
        assertThat(recommended)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "오늘 반복 일정",
                        "오늘 종료되는 반복 일정"
                );
    }

    @Test
    void getRecommendedTodos_잠든일정및완료일정제외() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        Todo active = todoRepository.save(
                new Todo("방치 14일 일정", "테스트 내용",
                        today.minusDays(15)));

        Todo sleeping = todoRepository.save(
                new Todo("방치 15일 일정", "테스트 내용",
                        today.minusDays(16)));

        Todo completed = todoRepository.save(
                new Todo("이전에 완료한 일회성 일정", "테스트 내용",
                        today));
        todoService.toggleTodo(completed.getId(), today.minusDays(1));

        Todo repeat = todoRepository.save(
                new Todo("오늘 완료한 반복 일정", "테스트 내용",
                        null, "THURSDAY", null));
        todoService.toggleTodo(repeat.getId(), today);

        entityManager.flush();

        entityManager.createQuery(
                "UPDATE Todo t SET t.updatedAt = :updatedAt WHERE t.id = :id")
                .setParameter("updatedAt", today.minusDays(14).atStartOfDay())
                .setParameter("id", active.getId())
                .executeUpdate();

        entityManager.createQuery(
                "UPDATE Todo t SET t.updatedAt = :updatedAt WHERE t.id = :id")
                .setParameter("updatedAt", today.minusDays(15).atStartOfDay())
                .setParameter("id", sleeping.getId())
                .executeUpdate();

        entityManager.clear();

        // when
        List<Todo> recommended = todoService.getRecommendedTodos(today);

        // then
        assertThat(recommended)
                .extracting(Todo::getTitle)
                .containsExactly("방치 14일 일정");
    }

    @Test
    void getRecommendedTodos_정렬순서검증() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        todoRepository.save(new Todo(
                "낮음 일회성", "테스트 내용",
                today.minusDays(3), null, null, Priority.LOW));

        todoRepository.save(new Todo(
                "높음 반복", "테스트 내용",
                null, "THURSDAY", null, Priority.HIGH));

        todoRepository.save(new Todo(
                "보통 일회성", "테스트 내용",
                today.minusDays(2), null, null, Priority.NORMAL));

        todoRepository.save(new Todo(
                "높음 일회성 늦은 마감", "테스트 내용",
                today.plusDays(3), null, null, Priority.HIGH));

        Todo older = todoRepository.save(new Todo(
                "높음 일회성 먼저 등록", "테스트 내용",
                today, null, null, Priority.HIGH));

        Todo newer = todoRepository.save(new Todo(
                "높음 일회성 나중 등록", "테스트 내용",
                today, null, null, Priority.HIGH));

        entityManager.flush();

        ReflectionTestUtils.setField(older, "createdAt",
                today.minusDays(2).atStartOfDay());
        ReflectionTestUtils.setField(newer, "createdAt",
                today.minusDays(1).atStartOfDay());

        // when
        List<Todo> recommended = todoService.getRecommendedTodos(today);

        // then
        assertThat(recommended)
                .extracting(Todo::getTitle)
                .containsExactly(
                        "높음 일회성 먼저 등록",
                        "높음 일회성 나중 등록",
                        "높음 일회성 늦은 마감",
                        "높음 반복",
                        "보통 일회성",
                        "낮음 일회성"
                );
    }

    @Test
    void getCompletedTodayTodos_오늘완료한일정만조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        Todo once = todoRepository.save(
                new Todo("오늘 완료한 일회성", "테스트 내용", today));
        todoService.toggleTodo(once.getId(), today);

        Todo repeat = todoRepository.save(
                new Todo("오늘 완료한 반복", "테스트 내용",
                        null, "THURSDAY", null));
        todoService.toggleTodo(repeat.getId(), today);

        Todo previous = todoRepository.save(
                new Todo("어제 완료한 일정", "테스트 내용", today));
        todoService.toggleTodo(previous.getId(), today.minusDays(1));

        todoRepository.save(
                new Todo("미완료 일정", "테스트 내용", today));

        Todo future = todoRepository.save(
                new Todo("추천 대상이 아닌 완료 일정", "테스트 내용",
                        today.plusDays(10)));
        todoService.toggleTodo(future.getId(), today);

        entityManager.flush();
        entityManager.clear();

        // when
        List<Todo> completed = todoService.getCompletedTodayTodos(today);

        // then
        assertThat(completed)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "오늘 완료한 일회성",
                        "오늘 완료한 반복",
                        "추천 대상이 아닌 완료 일정"
                );
    }

    @Test
    void getRecommendedTodos_완료되돌리기후다시추천() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);

        Todo once = todoRepository.save(
                new Todo("일회성 일정", "테스트 내용", today));

        Todo repeat = todoRepository.save(
                new Todo("반복 일정", "테스트 내용",
                        null, "THURSDAY", null));

        todoService.toggleTodo(once.getId(), today);
        todoService.toggleTodo(repeat.getId(), today);

        entityManager.flush();
        entityManager.clear();

        assertThat(todoService.getRecommendedTodos(today)).isEmpty();
        assertThat(todoService.getCompletedTodayTodos(today)).hasSize(2);

        // when
        todoService.toggleTodo(once.getId(), today);
        todoService.toggleTodo(repeat.getId(), today);

        entityManager.flush();
        entityManager.clear();

        // then
        assertThat(todoService.getCompletedTodayTodos(today)).isEmpty();

        assertThat(todoService.getRecommendedTodos(today))
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "일회성 일정",
                        "반복 일정"
                );
    }

    @Test
    void getTodosByStatus_전체조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);
        saveFilterTestTodos(today);

        // when
        List<Todo> todos = todoService.getTodosByStatus("all", today);

        // then: 잠든 일정까지 모두 조회됨
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "미완료 일회성",
                        "완료한 일회성",
                        "오늘 완료한 반복",
                        "반복 요일 아닌 반복",
                        "종료된 반복",
                        "방치 14일 일정",
                        "방치 15일 일정"
                );
    }

    @Test
    void getTodosByStatus_미완료조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);
        saveFilterTestTodos(today);

        // when
        List<Todo> todos = todoService.getTodosByStatus("active", today);

        // then: 반복 요일이 아닌 반복·종료된 반복은 포함, 완료·잠든 일정은 제외
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "미완료 일회성",
                        "반복 요일 아닌 반복",
                        "종료된 반복",
                        "방치 14일 일정"
                );
    }

    @Test
    void getTodosByStatus_완료조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);
        saveFilterTestTodos(today);

        // when
        List<Todo> todos = todoService.getTodosByStatus("done", today);

        // then: 완료한 일회성 + 오늘 완료한 반복만 조회됨
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "완료한 일회성",
                        "오늘 완료한 반복"
                );
    }

    @Test
    void getTodosByStatus_잠든일정조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);
        saveFilterTestTodos(today);

        // when
        List<Todo> todos = todoService.getTodosByStatus("sleeping", today);

        // then: 방치 15일째인 일정만 조회됨
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactly("방치 15일 일정");
    }

    @Test
    void getTodosByStatus_잘못된상태값은전체조회() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 10);
        saveFilterTestTodos(today);

        // when: 정해지지 않은 상태 값으로 조회
        List<Todo> todos = todoService.getTodosByStatus("abc", today);

        // then: 전체 조회와 같이 7개 모두 조회됨
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactlyInAnyOrder(
                        "미완료 일회성",
                        "완료한 일회성",
                        "오늘 완료한 반복",
                        "반복 요일 아닌 반복",
                        "종료된 반복",
                        "방치 14일 일정",
                        "방치 15일 일정"
                );
    }

    @Test
    void getTodosByStatus_필터적용후최신등록순유지() throws InterruptedException {
        // given: 시간 차이를 두고 할 일 3개 등록, 가운데 할 일만 완료
        LocalDate today = LocalDate.now();

        todoService.createTodo(createRequest("먼저 등록한 미완료"));
        Thread.sleep(10);
        todoService.createTodo(createRequest("완료한 일정"));
        Thread.sleep(10);
        todoService.createTodo(createRequest("나중에 등록한 미완료"));

        Long completedId = todoService.getTodos().stream()
                .filter(todo -> todo.getTitle().equals("완료한 일정"))
                .findFirst()
                .orElseThrow()
                .getId();
        todoService.toggleTodo(completedId, today);

        entityManager.flush();
        entityManager.clear();

        // when: 미완료 필터 조회
        List<Todo> todos = todoService.getTodosByStatus("active", today);

        // then: 완료한 일정은 빠지고, 나중에 등록한 할 일이 먼저 옴
        assertThat(todos)
                .extracting(Todo::getTitle)
                .containsExactly("나중에 등록한 미완료", "먼저 등록한 미완료");
    }

    // 상태별 필터 테스트용 일정 7개 저장 (기준일: 목요일)
    private void saveFilterTestTodos(LocalDate today) {
        todoRepository.save(new Todo("미완료 일회성", "테스트 내용", today));

        Todo completedOnce = todoRepository.save(
                new Todo("완료한 일회성", "테스트 내용", today));
        todoService.toggleTodo(completedOnce.getId(), today.minusDays(1));

        Todo completedRepeat = todoRepository.save(
                new Todo("오늘 완료한 반복", "테스트 내용",
                        null, "THURSDAY", null));
        todoService.toggleTodo(completedRepeat.getId(), today);

        Todo otherDayRepeat = todoRepository.save(
                new Todo("반복 요일 아닌 반복", "테스트 내용",
                        null, "WEDNESDAY", null));
        todoService.toggleTodo(otherDayRepeat.getId(), today.minusDays(1));

        todoRepository.save(
                new Todo("종료된 반복", "테스트 내용",
                        null, "THURSDAY", today.minusDays(1)));

        Todo active = todoRepository.save(
                new Todo("방치 14일 일정", "테스트 내용", today.minusDays(15)));

        Todo sleeping = todoRepository.save(
                new Todo("방치 15일 일정", "테스트 내용", today.minusDays(16)));

        entityManager.flush();

        entityManager.createQuery(
                "UPDATE Todo t SET t.updatedAt = :updatedAt WHERE t.id = :id")
                .setParameter("updatedAt", today.minusDays(14).atStartOfDay())
                .setParameter("id", active.getId())
                .executeUpdate();

        entityManager.createQuery(
                "UPDATE Todo t SET t.updatedAt = :updatedAt WHERE t.id = :id")
                .setParameter("updatedAt", today.minusDays(15).atStartOfDay())
                .setParameter("id", sleeping.getId())
                .executeUpdate();

        entityManager.clear();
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
