package com.aresa.med.service;

import com.aresa.med.domain.OutboxEvent;
import com.aresa.med.domain.OutboxStatus;
import com.aresa.med.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Event ghi cùng transaction nghiệp vụ. Relay RabbitMQ chưa có: event ở trạng thái PENDING. */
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
