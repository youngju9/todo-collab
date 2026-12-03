package com.todo.repository;

import com.todo.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    // 방치 알림 일수만 변경 (@PreUpdate가 실행되지 않아 수정일 유지)
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Todo t SET t.notifiedDay = :notifiedDay WHERE t.id = :id")
    int updateNotifiedDay(@Param("id") Long id, @Param("notifiedDay") Integer notifiedDay);
}
