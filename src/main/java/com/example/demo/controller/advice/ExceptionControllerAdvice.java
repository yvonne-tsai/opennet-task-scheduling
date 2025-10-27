package com.example.demo.controller.advice;

import com.example.demo.dto.ResponseDTO;
import com.example.demo.enums.ErrorEnum;
import com.example.demo.service.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class ExceptionControllerAdvice {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity exception(final BusinessException e) {
        ErrorEnum errorEnum = e.getError();
        ResponseDTO<Object> responseDTO = new ResponseDTO<>(errorEnum.getCode(), errorEnum.getMessage());
        return ResponseEntity.status(errorEnum.getStatus()).body(responseDTO);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity exception(final Exception e) {
        log.error("[Exception]", e);
        ResponseDTO<Object> responseDTO = new ResponseDTO<>(ErrorEnum.INTERNAL_ERROR.getCode(), ErrorEnum.INTERNAL_ERROR.getMessage());
        return ResponseEntity.status(ErrorEnum.INTERNAL_ERROR.getStatus()).body(responseDTO);
    }
}
