package com.aresa.gov.adapter.in.web;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.aresa.gov.domain.exception.ConflictException;
import com.aresa.gov.domain.exception.ForbiddenException;
import com.aresa.gov.domain.exception.IdempotencyConflictException;
import com.aresa.gov.domain.exception.NotFoundException;
import com.aresa.gov.domain.exception.ValidationException;

import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private String correlationId() {
        return UUID.randomUUID().toString();
    }

    private ResponseEntity<ApiResponse<?>> build(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ApiResponse.builder()
                .code(code).message(message).correlationId(correlationId()).build());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiResponse<?>> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "RESOURCE_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiResponse<?>> handleForbidden(ForbiddenException ex) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<?>> handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, "STATE_CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ApiResponse<?>> handleIdempotencyConflict(IdempotencyConflictException ex) {
        return build(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiResponse<?>> handleBadRequest(ValidationException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> fieldErrors.put(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.builder()
                .code("VALIDATION_ERROR").message("Du lieu khong hop le").data(fieldErrors)
                .correlationId(correlationId()).build());
    }

    /** Body JSON hỏng / sai kiểu (vd UUID sai định dạng trong body). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<?>> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Body không đọc được hoặc sai kiểu dữ liệu");
    }

    /** Path/query sai kiểu, vd /cases/abc thay vì UUID. */
    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<ApiResponse<?>> handleTypeMismatch(TypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Tham số sai định dạng: " + ex.getPropertyName());
    }

    /** UUID.fromString(...) và các giá trị sai định dạng khác. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<?>> handleIllegalArgument(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Giá trị không hợp lệ (vd UUID sai định dạng)");
    }

    /** Hai request cùng lúc đụng unique constraint (idempotencyKey, usage key...). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<?>> handleIntegrity(DataIntegrityViolationException ex) {
        log.warn("Integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "DUPLICATE_OPERATION", "Thao tác trùng hoặc vi phạm ràng buộc, hãy thử lại");
    }

    /** @Version: hai người cùng sửa một bản ghi. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<?>> handleOptimistic(ObjectOptimisticLockingFailureException ex) {
        return build(HttpStatus.CONFLICT, "STATE_CONFLICT", "Dữ liệu đã bị thay đổi bởi request khác, hãy tải lại");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleOther(Exception ex) {
        if (ex instanceof ErrorResponse er) {      // 404/405/415... do Spring MVC sinh ra
            return build(HttpStatus.valueOf(er.getStatusCode().value()), "HTTP_ERROR", "Yêu cầu không hợp lệ");
        }
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Lỗi hệ thống");
    }
}
