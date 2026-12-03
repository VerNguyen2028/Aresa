package com.aresa.exception;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.aresa.common.ApiResponse;

/**
 * Ánh xạ lỗi nghiệp vụ PRO sang mã lỗi chuẩn SFS §2.2
 * (VALIDATION_ERROR/RESOURCE_UNAVAILABLE/FORBIDDEN/STATE_CONFLICT/DUPLICATE_OPERATION).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private String correlationId() {
        return UUID.randomUUID().toString();
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<?>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.builder()
                .code("RESOURCE_UNAVAILABLE").message(ex.getMessage()).correlationId(correlationId()).build());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiResponse<?>> handleForbidden(ForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.builder()
                .code("FORBIDDEN").message(ex.getMessage()).correlationId(correlationId()).build());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<?>> handleConflict(ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.builder()
                .code("STATE_CONFLICT").message(ex.getMessage()).correlationId(correlationId()).build());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiResponse<?>> handleConcurrentWrite(RuntimeException error) {
        return handleConflict(new ConflictException("Hồ sơ đã thay đổi. Vui lòng tải lại."));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse<?>> handleBadRequest(BadRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.builder()
                .code("VALIDATION_ERROR").message(ex.getMessage()).correlationId(correlationId()).build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> fieldErrors.put(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.builder()
                .code("VALIDATION_ERROR").message("Du lieu khong hop le").data(fieldErrors)
                .correlationId(correlationId()).build());
    }
}
