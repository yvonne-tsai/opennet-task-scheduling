package com.example.demo.repository;

import com.example.demo.enums.TaskStatusEnum;
import com.example.demo.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Optional<Task> findByTaskId(String taskId);

    boolean existsTasksByTaskId(String taskId);

    List<Task> findByStatus(TaskStatusEnum status);
}
