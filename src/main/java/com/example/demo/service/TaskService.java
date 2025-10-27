package com.example.demo.service;

import com.example.demo.dto.CreateTaskRequestDTO;
import com.example.demo.dto.ListDTO;
import com.example.demo.dto.TaskDTO;
import com.example.demo.dto.TaskPayloadDTO;
import com.example.demo.enums.ErrorEnum;
import com.example.demo.enums.TaskStatusEnum;
import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import com.example.demo.service.exception.BusinessException;
import com.example.demo.service.redis.RedisService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final ObjectMapper objectMapper;
    private final TaskRepository taskRepository;
    private final RedisService redisService;

    /**
     * create task
     */
    public void createTask(final CreateTaskRequestDTO requestDTO){
        // check duplicated taskId
        if (taskRepository.existsTasksByTaskId(requestDTO.getTaskId())) {
            throw new BusinessException(ErrorEnum.DUPLICATED_TASK_ID);
        }

        // check executedAt is valid or not
        if(requestDTO.getExecuteAt().isBefore(Instant.now())) {
            throw new BusinessException(ErrorEnum.INVALID_EXECUTED_TIME);
        }

        Task task = new Task();
        task.setTaskId(requestDTO.getTaskId());
        task.setExecuteAt(requestDTO.getExecuteAt());
        task.setPayloadType(requestDTO.getPayload().getType());
        task.setPayload(objectMapper.convertValue(requestDTO.getPayload(), new TypeReference<>() {}));
        task.setStatus(TaskStatusEnum.PENDING);
        Task savedTask = taskRepository.save(task);

        redisService.addPendingTask(savedTask.getTaskId(), savedTask.getExecuteAt());
    }

    /**
     * query task by taskId
     */
    public TaskDTO queryTaskByTaskId(final String taskId){
        Task task = taskRepository.findByTaskId(taskId).orElseThrow(() -> new BusinessException(ErrorEnum.TASK_NOT_FOUND));
        return TaskDTO.builder()
                .taskId(taskId)
                .executeAt(task.getExecuteAt())
                .status(task.getStatus())
                .payload(objectMapper.convertValue(task.getPayload(), TaskPayloadDTO.class))
                .build();
    }

    /**
     * delete task by taskId
     */
    public void deleteTaskByTaskId(final String taskId){
        Task task = taskRepository.findByTaskId(taskId).orElseThrow(() -> new BusinessException(ErrorEnum.TASK_NOT_FOUND));
        task.setStatus(TaskStatusEnum.CANCELLED);
        taskRepository.save(task);
    }

    /**
     * query tasks by status
     */
    public ListDTO<TaskDTO> queryTasksByStatus(final TaskStatusEnum status){
        List<Task> tasks = taskRepository.findByStatus(status);
        List<TaskDTO> taskDTO = tasks.stream().map(task -> TaskDTO.builder()
                .taskId(task.getTaskId())
                .executeAt(task.getExecuteAt())
                .status(task.getStatus())
                .payload(objectMapper.convertValue(task.getPayload(), TaskPayloadDTO.class))
                .build()).toList();

        return new ListDTO<>(taskDTO);
    }
}
