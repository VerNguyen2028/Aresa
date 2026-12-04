package com.aresa.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.CommandContextDto;
import com.aresa.entity.OperationLog;
import com.aresa.entity.OperationState;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.repository.OperationLogRepository;

import lombok.RequiredArgsConstructor;

/**
 * Áp dụng quy tắc idempotency mục 2: cùng idempotencyKey + cùng payloadHash
 * -> trả lại operation cũ (replay); cùng key khác hash -> IDEMPOTENCY_CONFLICT.
 *
 * MVP: khóa đơn giản trên idempotencyKey (chưa gộp principal/action/target
 * như contract mô tả đầy đủ — ghi rõ trong OperationLog javadoc).
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final OperationLogRepository operationLogRepository;

    /** Trả về operation đã có nếu là replay hợp lệ; rỗng nếu là request mới cần xử lý. */
    @Transactional
    public Optional<OperationLog> begin(CommandContextDto ctx) {
        Optional<OperationLog> existing = operationLogRepository.findByIdempotencyKey(ctx.getIdempotencyKey());
        if (existing.isPresent()) {
            OperationLog log = existing.get();
            if (!log.getPayloadHash().equals(ctx.getPayloadHash())) {
                throw new IdempotencyConflictException(
                        "idempotencyKey đã dùng với payload khác: " + ctx.getIdempotencyKey());
            }
            return Optional.of(log); // replay: trả lại kết quả cũ, không xử lý lại
        }

        OperationLog log = new OperationLog();
        log.setId(UUID.fromString(ctx.getOperationId()));
        log.setIdempotencyKey(ctx.getIdempotencyKey());
        log.setPayloadHash(ctx.getPayloadHash());
        log.setState(OperationState.PREPARING);
        operationLogRepository.save(log);
        return Optional.empty();
    }

    @Transactional
    public void commit(String operationId, String resourceId) {
        OperationLog log = operationLogRepository.findById(UUID.fromString(operationId))
                .orElseThrow(() -> new IllegalStateException("OperationLog không tồn tại: " + operationId));
        log.setState(OperationState.COMMITTED);
        log.setResourceId(resourceId);
        operationLogRepository.save(log);
    }

    @Transactional
    public void abort(String operationId, String errorCode) {
        OperationLog log = operationLogRepository.findById(UUID.fromString(operationId))
                .orElseThrow(() -> new IllegalStateException("OperationLog không tồn tại: " + operationId));
        log.setState(OperationState.ABORTED);
        log.setErrorCode(errorCode);
        operationLogRepository.save(log);
    }

    public Optional<OperationLog> findById(String operationId) {
        try {
            return operationLogRepository.findById(UUID.fromString(operationId));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
