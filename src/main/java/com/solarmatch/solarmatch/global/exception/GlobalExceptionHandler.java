package com.solarmatch.solarmatch.global.exception;

import com.solarmatch.solarmatch.global.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
@Hidden
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Multipart 요청에서 필수 파라미터가 누락된 경우
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingServletRequestPartException(
            MissingServletRequestPartException e) {
        log.warn("필수 요청 파라미터 누락: {}", e.getMessage());
        
        String message = "파일이 필요합니다. 'file' 파라미터로 이미지 파일을 업로드해주세요.";
        if (e.getRequestPartName() != null) {
            message = String.format("'%s' 파라미터가 필요합니다. 파일을 업로드해주세요.", e.getRequestPartName());
        }
        
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }
}

