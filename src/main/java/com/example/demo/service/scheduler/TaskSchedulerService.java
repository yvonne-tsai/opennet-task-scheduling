package com.example.demo.service.scheduler;

import com.example.demo.constant.CommonConstant;
import com.example.demo.dto.TaskPayloadDTO;
import com.example.demo.enums.TaskStatusEnum;
import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import com.example.demo.service.redis.RedisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "scheduler.switch.task", havingValue = "true")
public class TaskSchedulerService {

    private final TaskRepository taskRepository;
    private final RedisService redisService;
    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(cron = "${scheduler.time.task}")
    public void triggerTaskScheduler() {
        Set<String> pendingTaskIds = redisService.getDueTaskIds();

        for (String taskId : pendingTaskIds) {
            // 先刪除pending task, 避免下一次排程取得
            redisService.removePendingTask(taskId);
            processTask(taskId);
        }
    }

    private void processTask(final String taskId) {
        Optional<Task> taskOpt = taskRepository.findByTaskId(taskId);
        if (taskOpt.isEmpty()) {
            log.warn("taskId {} is in ZSET but not found in DB", taskId);
            return;
        }

        Task task = taskOpt.get();
        task.setTriggeredAt(Instant.now());

        // 檢查狀態
        if (TaskStatusEnum.PENDING != task.getStatus()) {
            log.warn("taskId {} status is {}, no need to execute", taskId, task.getStatus());
            return;
        }

        try {
            rocketMQTemplate.convertAndSend(CommonConstant.MQ_TASK_TOPIC, objectMapper.convertValue(task.getPayload(), TaskPayloadDTO.class));
            log.info("[TaskSchedulerService-processTask] finished sending task to MQ");
            task.setStatus(TaskStatusEnum.TRIGGERED);
        } catch (Exception e) {
            log.error("[TaskSchedulerService-processTask] send task to MQ failed", e);
            task.setStatus(TaskStatusEnum.FAILED);
        }
        taskRepository.save(task);
    }
}
