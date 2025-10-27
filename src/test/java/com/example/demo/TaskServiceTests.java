package com.example.demo;

import com.example.demo.dto.CreateTaskRequestDTO;
import com.example.demo.dto.PageDTO;
import com.example.demo.dto.TaskDTO;
import com.example.demo.dto.TaskPayloadDTO;
import com.example.demo.enums.TaskStatusEnum;
import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import com.example.demo.service.TaskService;
import com.example.demo.service.exception.BusinessException;
import com.example.demo.service.redis.RedisService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTests {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private RedisService redisService;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private TaskService taskService;

    private CreateTaskRequestDTO createTaskRequest;
    private Task task;
    private Instant executeAt;
    private static final String TASK_ID = "task-test-001";

    private static final String REDIS_ZSET_KEY = "tasks:pending";

    @BeforeEach
    void setUp() {
        executeAt = Instant.now().plus(1, ChronoUnit.DAYS);

        TaskPayloadDTO payload = new TaskPayloadDTO("email", "test@example.com", "Test message");

        createTaskRequest = new CreateTaskRequestDTO(
                TASK_ID,
                executeAt,
                payload
        );

        task = new Task();
        task.setTaskId(TASK_ID);
        task.setStatus(TaskStatusEnum.PENDING);
        task.setExecuteAt(executeAt);
        task.setPayloadType(payload.getType());
        task.setPayload(objectMapper.convertValue(payload, new TypeReference<>() {}));
    }


    @Test
    void createTask_Success() {
        Instant executeAt = Instant.now().plus(1, ChronoUnit.DAYS);
        TaskPayloadDTO payload = new TaskPayloadDTO("email", "test@example.com", "Test message");
        CreateTaskRequestDTO createTaskRequest = new CreateTaskRequestDTO(TASK_ID, executeAt, payload);

        when(taskRepository.existsByTaskId(TASK_ID)).thenReturn(false);

        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        taskService.createTask(createTaskRequest);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(1)).save(taskCaptor.capture());

        Task savedTask = taskCaptor.getValue();
        assertNotNull(savedTask, "save(...) 的入參不應為 null");

        assertEquals(TASK_ID, savedTask.getTaskId());
        assertEquals(TaskStatusEnum.PENDING, savedTask.getStatus());
        assertEquals(executeAt, savedTask.getExecuteAt());
        assertEquals("email", savedTask.getPayloadType());

        // 也驗證有呼叫到 redisService
        verify(redisService, times(1)).addPendingTask(eq(TASK_ID), eq(executeAt));
    }

    // -------------------- 新增：重複task ID -> 400 --------------------
    @Test
    void createTask_ConflictWhenIdExists() {
        when(taskRepository.existsByTaskId(TASK_ID)).thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.createTask(createTaskRequest)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getError().getStatus());
        verify(taskRepository, never()).save(any(Task.class));
        verify(zSetOperations, never()).add(anyString(), anyString(), anyDouble());
    }

    @Test
    void cancelTask_Success() {
        task.setStatus(TaskStatusEnum.PENDING); // 只有 PENDING -> CANCELLED 才會移除 pending
        when(taskRepository.findByTaskId(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        taskService.cancelTaskByTaskId(TASK_ID);

        // Assert：DB 有寫回且狀態變更為 CANCELLED
        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(1)).save(taskCaptor.capture());
        assertEquals(TaskStatusEnum.CANCELLED, taskCaptor.getValue().getStatus());

        // Assert：透過封裝的 redisService 移除 pending
        verify(redisService, times(1)).removePendingTask(eq(TASK_ID));
        verifyNoInteractions(zSetOperations); // 確保沒有直接使用底層
    }

    @Test
    void cancelTask_Success_PendingToCancelled_RemovesFromRedis() {
        // Arrange
        task.setStatus(TaskStatusEnum.PENDING);
        when(taskRepository.findByTaskId(TASK_ID)).thenReturn(Optional.of(task));
        // 若方法內會用 save(...) 的回傳值，避免回 null
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        taskService.cancelTaskByTaskId(TASK_ID);

        // Assert：DB 寫回且狀態變更為 CANCELLED
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository, times(1)).save(captor.capture());
        Task saved = captor.getValue();
        assertNotNull(saved);
        assertEquals(TaskStatusEnum.CANCELLED, saved.getStatus());

        // Assert：有從 Redis pending 集合移除
        verify(redisService, times(1)).removePendingTask(eq(TASK_ID));

        // 查詢命中
        verify(taskRepository, times(1)).findByTaskId(TASK_ID);
        verifyNoMoreInteractions(taskRepository);
    }

    @Test
    void cancelTask_NotFound() {
        when(taskRepository.findByTaskId(TASK_ID)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.cancelTaskByTaskId(TASK_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getError().getStatus());
        verify(taskRepository, never()).save(any(Task.class));
        verify(zSetOperations, never()).remove(anyString(), anyString());
    }

    @Test
    void cancelTask_ConflictWhenNotPending() {
        task.setStatus(TaskStatusEnum.TRIGGERED);
        when(taskRepository.findByTaskId(TASK_ID)).thenReturn(Optional.of(task));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> taskService.cancelTaskByTaskId(TASK_ID));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getError().getStatus());

        verify(taskRepository, never()).save(any(Task.class));
        verify(redisService, never()).removePendingTask(anyString());
    }

    @Test
    void listTasksByStatus_NonPending_ReadsFromDB() {
        // Arrange
        Task cancelledTask = new Task();
        cancelledTask.setTaskId("task-cancelled-002");
        cancelledTask.setStatus(TaskStatusEnum.CANCELLED);

        // Repository 不走分頁：直接回傳 List<Task>
        List<Task> dbList = List.of(cancelledTask);
        when(taskRepository.findByStatus(TaskStatusEnum.CANCELLED)).thenReturn(dbList);

        // Act：Service 也不帶 pageable，直接依狀態查
        PageDTO<TaskDTO> result = taskService.queryTasksByStatus(TaskStatusEnum.CANCELLED);

        // Assert
        List<TaskDTO> list = result.getList();
        assertEquals(1, list.size());
        assertEquals("task-cancelled-002", list.getFirst().getTaskId());
        verify(taskRepository, times(1)).findByStatus(TaskStatusEnum.CANCELLED);
    }
}
