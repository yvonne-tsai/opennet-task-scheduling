package com.example.demo.dto;

import com.example.demo.enums.TaskStatusEnum;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class TaskDTO {

    private String taskId;

    private TaskStatusEnum status;

    private TaskPayloadDTO payload;

    private Instant executeAt;
}
