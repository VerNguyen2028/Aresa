package com.aresa.adapter.out.persistence;

import com.aresa.domain.OutboxEvent;
import com.aresa.adapter.out.persistence.repository.OutboxEventRepository;
import com.aresa.application.port.out.OutboxPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Store the event in the SAME local DB transaction as its business mutation. */
@Service
@RequiredArgsConstructor
public class OutboxWriter implements OutboxPort {
    private final OutboxEventRepository repository;
    private final ObjectMapper mapper;
    private final SecureRandom rng = new SecureRandom();
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String type, String route, String aggregateId,
                       long aggregateVersion, String causationId, Map<String, ?> payload) {
        if (aggregateVersion < 1) throw new IllegalArgumentException("Version must be positive");
        String id = UUID.randomUUID().toString();
        Instant at = Instant.now();
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", id);
        envelope.put("eventType", type);
        envelope.put("schemaVersion", "1.0");
        envelope.put("occurredAt", at.toString());
        envelope.put("producer", "FE");
        envelope.put("aggregateId", aggregateId);
        envelope.put("aggregateVersion", Long.toString(aggregateVersion));
        envelope.put("correlationId", UUID.randomUUID().toString());
        envelope.put("causationId", causationId);
        // Standalone W3C trace context when request tracing is not yet bound.
        byte[] trace = new byte[16], span = new byte[8];
        rng.nextBytes(trace); rng.nextBytes(span);
        envelope.put("traceparent", "00-" + java.util.HexFormat.of().formatHex(trace)
                + "-" + java.util.HexFormat.of().formatHex(span) + "-01");
        envelope.put("payload", payload);
        OutboxEvent record = new OutboxEvent();
        record.setId(id);
        record.setRoutingKey(route);
        try { record.setEnvelope(mapper.writeValueAsString(envelope)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize outbox", e); }
        record.setOccurredAt(at);
        record.setAttempts(0);
        repository.save(Objects.requireNonNull(PersistenceMapper.toEntity(record)));
    }
}
