package com.example.demo.service.exception;

import com.example.demo.enums.ErrorEnum;

public class BusinessException extends RuntimeException {

    private final ErrorEnum error;

    public BusinessException(ErrorEnum error) {
        super(error.getMessage());
        this.error = error;
    }

    public ErrorEnum getError() {
        return error;
    }
}
