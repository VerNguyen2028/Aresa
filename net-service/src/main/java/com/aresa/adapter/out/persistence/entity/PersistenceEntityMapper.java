package com.aresa.adapter.out.persistence.entity;

/** Translates persistence records at the outbound adapter boundary. */
public final class PersistenceEntityMapper {
    private PersistenceEntityMapper() {}

    public static com.aresa.domain.Connection toDomain(Connection entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.Connection();
        result.setId(entity.getId());
        result.setUserLowId(entity.getUserLowId());
        result.setUserHighId(entity.getUserHighId());
        result.setVersion(entity.getVersion());
        result.setCreatedAt(entity.getCreatedAt());
        return result;
    }

    public static Connection toEntity(com.aresa.domain.Connection model) {
        if (model == null) return null;
        var result = new Connection();
        result.setId(model.getId());
        result.setUserLowId(model.getUserLowId());
        result.setUserHighId(model.getUserHighId());
        result.setVersion(model.getVersion());
        result.setCreatedAt(model.getCreatedAt());
        return result;
    }

    public static com.aresa.domain.ConnectionInvitation toDomain(ConnectionInvitation entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.ConnectionInvitation();
        result.setId(entity.getId());
        result.setSenderId(entity.getSenderId());
        result.setReceiverId(entity.getReceiverId());
        result.setPairLowId(entity.getPairLowId());
        result.setPairHighId(entity.getPairHighId());
        result.setMessage(entity.getMessage());
        result.setStatus(entity.getStatus());
        result.setVersion(entity.getVersion());
        result.setCreatedAt(entity.getCreatedAt());
        result.setUpdatedAt(entity.getUpdatedAt());
        return result;
    }

    public static ConnectionInvitation toEntity(com.aresa.domain.ConnectionInvitation model) {
        if (model == null) return null;
        var result = new ConnectionInvitation();
        result.setId(model.getId());
        result.setSenderId(model.getSenderId());
        result.setReceiverId(model.getReceiverId());
        result.setPairLowId(model.getPairLowId());
        result.setPairHighId(model.getPairHighId());
        result.setMessage(model.getMessage());
        result.setStatus(model.getStatus());
        result.setVersion(model.getVersion());
        result.setCreatedAt(model.getCreatedAt());
        result.setUpdatedAt(model.getUpdatedAt());
        return result;
    }

    public static com.aresa.domain.FollowEdge toDomain(FollowEdge entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.FollowEdge();
        result.setId(entity.getId());
        result.setFollowerId(entity.getFollowerId());
        result.setTargetType(entity.getTargetType());
        result.setTargetId(entity.getTargetId());
        result.setCreatedAt(entity.getCreatedAt());
        return result;
    }

    public static FollowEdge toEntity(com.aresa.domain.FollowEdge model) {
        if (model == null) return null;
        var result = new FollowEdge();
        result.setId(model.getId());
        result.setFollowerId(model.getFollowerId());
        result.setTargetType(model.getTargetType());
        result.setTargetId(model.getTargetId());
        result.setCreatedAt(model.getCreatedAt());
        return result;
    }

    public static com.aresa.domain.HiddenConnectionSuggestion toDomain(HiddenConnectionSuggestion entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.HiddenConnectionSuggestion();
        result.setId(entity.getId());
        result.setUserId(entity.getUserId());
        result.setTargetUserId(entity.getTargetUserId());
        result.setFeedback(entity.getFeedback());
        result.setCreatedAt(entity.getCreatedAt());
        return result;
    }

    public static HiddenConnectionSuggestion toEntity(com.aresa.domain.HiddenConnectionSuggestion model) {
        if (model == null) return null;
        var result = new HiddenConnectionSuggestion();
        result.setId(model.getId());
        result.setUserId(model.getUserId());
        result.setTargetUserId(model.getTargetUserId());
        result.setFeedback(model.getFeedback());
        result.setCreatedAt(model.getCreatedAt());
        return result;
    }

    public static com.aresa.domain.IdempotencyRecord toDomain(IdempotencyRecord entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.IdempotencyRecord();
        result.setId(entity.getId());
        result.setPrincipalId(entity.getPrincipalId());
        result.setAction(entity.getAction());
        result.setTarget(entity.getTarget());
        result.setIdempotencyKey(entity.getIdempotencyKey());
        result.setRequestHash(entity.getRequestHash());
        result.setResponseJson(entity.getResponseJson());
        result.setCreatedAt(entity.getCreatedAt());
        return result;
    }

    public static IdempotencyRecord toEntity(com.aresa.domain.IdempotencyRecord model) {
        if (model == null) return null;
        var result = new IdempotencyRecord();
        result.setId(model.getId());
        result.setPrincipalId(model.getPrincipalId());
        result.setAction(model.getAction());
        result.setTarget(model.getTarget());
        result.setIdempotencyKey(model.getIdempotencyKey());
        result.setRequestHash(model.getRequestHash());
        result.setResponseJson(model.getResponseJson());
        result.setCreatedAt(model.getCreatedAt());
        return result;
    }

    public static com.aresa.domain.OutboxEvent toDomain(OutboxEvent entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.OutboxEvent();
        result.setId(entity.getId());
        result.setRoutingKey(entity.getRoutingKey());
        result.setEnvelope(entity.getEnvelope());
        result.setOccurredAt(entity.getOccurredAt());
        result.setLeaseUntil(entity.getLeaseUntil());
        result.setSentAt(entity.getSentAt());
        result.setAttempts(entity.getAttempts());
        return result;
    }

    public static OutboxEvent toEntity(com.aresa.domain.OutboxEvent model) {
        if (model == null) return null;
        var result = new OutboxEvent();
        result.setId(model.getId());
        result.setRoutingKey(model.getRoutingKey());
        result.setEnvelope(model.getEnvelope());
        result.setOccurredAt(model.getOccurredAt());
        result.setLeaseUntil(model.getLeaseUntil());
        result.setSentAt(model.getSentAt());
        result.setAttempts(model.getAttempts());
        return result;
    }

    public static com.aresa.domain.BlockEdge toDomain(BlockEdge entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.BlockEdge();
        result.setId(entity.getId());
        result.setBlockerId(entity.getBlockerId());
        result.setBlockedUserId(entity.getBlockedUserId());
        result.setCreatedAt(entity.getCreatedAt());
        return result;
    }

    public static BlockEdge toEntity(com.aresa.domain.BlockEdge model) {
        if (model == null) return null;
        var result = new BlockEdge();
        result.setId(model.getId());
        result.setBlockerId(model.getBlockerId());
        result.setBlockedUserId(model.getBlockedUserId());
        result.setCreatedAt(model.getCreatedAt());
        return result;
    }

    public static com.aresa.domain.ConnectionPair toDomain(ConnectionPair entity) {
        if (entity == null) return null;
        var result = new com.aresa.domain.ConnectionPair();
        result.setId(entity.getId());
        result.setLowUserId(entity.getLowUserId());
        result.setHighUserId(entity.getHighUserId());
        result.setVersion(entity.getVersion());
        result.setUpdatedAt(entity.getUpdatedAt());
        return result;
    }

    public static ConnectionPair toEntity(com.aresa.domain.ConnectionPair model) {
        if (model == null) return null;
        var result = new ConnectionPair();
        result.setId(model.getId());
        result.setLowUserId(model.getLowUserId());
        result.setHighUserId(model.getHighUserId());
        result.setVersion(model.getVersion());
        result.setUpdatedAt(model.getUpdatedAt());
        return result;
    }
}
