package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateTaskRequestDTO {

    @NotBlank
    private String taskId;

    @NotNull
    private Instant executeAt;

    @NotNull
    private TaskPayloadDTO payload;
}
