package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class CreateTaskRequestDTO {

    @NotBlank
    private String taskId;

    @NotNull
    private Instant executeAt;

    @NotNull
    private TaskPayloadDTO payload;
}
