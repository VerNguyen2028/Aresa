package com.aresa.gov.service;

import com.aresa.gov.domain.OutboxEvent;
import com.aresa.gov.domain.OutboxStatus;
import com.aresa.gov.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Ghi event vào bảng outbox TRONG CÙNG transaction với thay đổi nghiệp vụ.
 * Relay (RabbitMQ publisher confirm) chưa có: event nằm PENDING cho tới khi bạn cài relay.
 */
@Service
@RequiredArgsConstructor
public class OutboxService {
    private final OutboxEventRepository repo;
    private final ObjectMapper mapper;

    public void append(String type, String aggregateId, long version, Map<String, Object> payload) {
        OutboxEvent e = new OutboxEvent();
        e.setEventId(UUID.randomUUID());
        e.setEventType(type);
        e.setAggregateId(aggregateId);
        e.setAggregateVersion(version);
        e.setStatus(OutboxStatus.PENDING);
        try {
            e.setPayload(mapper.writeValueAsString(payload));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
        repo.save(e);
    }
}
