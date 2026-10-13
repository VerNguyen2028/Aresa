package com.aresa.service;

import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.common.Idempotency;
import com.aresa.entity.IdempotencyRecord;
import com.aresa.exception.IdempotencyConflictException;
import com.aresa.repository.IdempotencyRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

/**
 * Bao một command idempotent. Không có key → chạy thẳng (vẫn chịu unique nghiệp vụ).
 * Có key: cùng key + cùng hash trả kết quả đã lưu, khác hash → 409 IDEMPOTENCY_CONFLICT.
 * Bản ghi được lưu cùng transaction với thao tác nên không có kết quả "ma".
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyRecordRepository records;
    private final ObjectMapper mapper;

    @Transactional
    public <T> T execute(String principalId, String action, String target, String key,
                         String requestHash, Class<T> type, Supplier<T> command) {
        String normalized = Idempotency.normalizeKey(key);
        if (normalized == null) {
            return command.get();
        }
        var existing = records.findByPrincipalIdAndActionAndTargetAndIdempotencyKey(
                principalId, action, target, normalized);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException("Idempotency key đã dùng cho payload khác");
            }
            try {
                return mapper.readValue(record.getResponseJson(), type);
            } catch (Exception e) {
                throw new IllegalStateException("Không đọc được kết quả idempotency đã lưu", e);
            }
        }
        T result = command.get();
        IdempotencyRecord record = new IdempotencyRecord();
        record.setPrincipalId(principalId);
        record.setAction(action);
        record.setTarget(target);
        record.setIdempotencyKey(normalized);
        record.setRequestHash(requestHash);
        try {
            record.setResponseJson(mapper.writeValueAsString(result));
        } catch (Exception e) {
            throw new IllegalStateException("Không lưu được kết quả idempotency", e);
        }
        records.saveAndFlush(record);
        return result;
    }
}
