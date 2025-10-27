package com.example.demo.controller;

import com.example.demo.dto.CreateTaskRequestDTO;
import com.example.demo.dto.ResponseDTO;
import com.example.demo.enums.TaskStatusEnum;
import com.example.demo.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<Void> createTask(@RequestBody final CreateTaskRequestDTO requestDTO) {
        taskService.createTask(requestDTO);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<ResponseDTO> queryTaskById(@PathVariable("taskId") final String taskId) {
        ResponseDTO<Object> responseDTO = ResponseDTO.builder()
                .data(taskService.queryTaskByTaskId(taskId))
                .build();
        return ResponseEntity.ok(responseDTO);
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTaskById(@PathVariable("taskId") final String taskId) {
        taskService.deleteTaskByTaskId(taskId);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<ResponseDTO> queryPendingTasks(@RequestParam("status") TaskStatusEnum status) {
        ResponseDTO<Object> responseDTO = ResponseDTO.builder()
                .data(taskService.queryTasksByStatus(status))
                .build();
        return ResponseEntity.ok(responseDTO);
    }

}
