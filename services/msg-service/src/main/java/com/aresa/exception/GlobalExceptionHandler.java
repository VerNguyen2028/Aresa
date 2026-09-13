package com.aresa.exception;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import com.aresa.common.ApiResponse;

import reactor.core.publisher.Mono;

/**
 * Ánh xạ lỗi MSG sang mã chuẩn SFS §2.2. Dùng Mono để không block event-loop WebFlux.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private String correlationId() {
        return UUID.randomUUID().toString();
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public Mono<ResponseEntity<ApiResponse<?>>> handleNotFound(ResourceNotFoundException ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.builder()
                .code("RESOURCE_UNAVAILABLE").message(ex.getMessage()).correlationId(correlationId()).build()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public Mono<ResponseEntity<ApiResponse<?>>> handleForbidden(ForbiddenException ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.builder()
                .code("FORBIDDEN").message(ex.getMessage()).correlationId(correlationId()).build()));
    }

    @ExceptionHandler(ConflictException.class)
    public Mono<ResponseEntity<ApiResponse<?>>> handleConflict(ConflictException ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.builder()
                .code("STATE_CONFLICT").message(ex.getMessage()).correlationId(correlationId()).build()));
    }

    @ExceptionHandler(BadRequestException.class)
    public Mono<ResponseEntity<ApiResponse<?>>> handleBadRequest(BadRequestException ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.builder()
                .code("VALIDATION_ERROR").message(ex.getMessage()).correlationId(correlationId()).build()));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ApiResponse<?>>> handleValidation(WebExchangeBindException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getFieldErrors().forEach(e -> fieldErrors.put(e.getField(), e.getDefaultMessage()));
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.builder()
                .code("VALIDATION_ERROR").message("Du lieu khong hop le").data(fieldErrors)
                .correlationId(correlationId()).build()));
    }
}
