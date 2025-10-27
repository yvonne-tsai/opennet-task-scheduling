package com.example.demo.enums;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@RequiredArgsConstructor
public enum ErrorEnum {

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "internal error"),
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "Task not found"),
    DUPLICATED_TASK_ID(HttpStatus.BAD_REQUEST, "DUPLICATED_TASK_ID", "Duplicated task ID"),
    INVALID_EXECUTED_TIME(HttpStatus.BAD_REQUEST, "INVALID_EXECUTED_TIME", "Invalid executed time"),
    ONLY_ALLOW_TO_CANCEL_PENDING_TASK(HttpStatus.BAD_REQUEST, "ONLY_ALLOW_TO_CANCEL_PENDING_TASK", "Only allow to cancel pending task");

    private final HttpStatus status;
    private final String code;
    private final String message;

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
}
