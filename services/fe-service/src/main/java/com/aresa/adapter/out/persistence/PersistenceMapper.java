package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.CommentEntity;
import com.aresa.adapter.out.persistence.entity.HiddenPostEntity;
import com.aresa.adapter.out.persistence.entity.OutboxEventEntity;
import com.aresa.adapter.out.persistence.entity.PostAudienceEntity;
import com.aresa.adapter.out.persistence.entity.PostEntity;
import com.aresa.adapter.out.persistence.entity.ProcessedEventEntity;
import com.aresa.adapter.out.persistence.entity.ReactionEntity;
import com.aresa.adapter.out.persistence.entity.RepostReferenceEntity;
import com.aresa.adapter.out.persistence.entity.SavedPostEntity;
import com.aresa.domain.Comment;
import com.aresa.domain.HiddenPost;
import com.aresa.domain.OutboxEvent;
import com.aresa.domain.Post;
import com.aresa.domain.PostAudience;
import com.aresa.domain.ProcessedEvent;
import com.aresa.domain.Reaction;
import com.aresa.domain.RepostReference;
import com.aresa.domain.SavedPost;

public final class PersistenceMapper {
    private PersistenceMapper() {}

    public static PostEntity toEntity(Post value) {
        if (value == null) return null;
        PostEntity entity = new PostEntity();
        entity.setId(value.getId());
        entity.setAuthorId(value.getAuthorId());
        entity.setBody(value.getBody());
        entity.setState(value.getState());
        entity.setEdited(value.isEdited());
        entity.setVersion(value.getVersion());
        entity.setClientOperationId(value.getClientOperationId());
        entity.setRequestHash(value.getRequestHash());
        entity.setPublishedAt(value.getPublishedAt());
        entity.setCreatedAt(value.getCreatedAt());
        entity.setUpdatedAt(value.getUpdatedAt());
        return entity;
    }

    public static Post toDomain(PostEntity entity) {
        if (entity == null) return null;
        Post value = new Post();
        value.setId(entity.getId());
        value.setAuthorId(entity.getAuthorId());
        value.setBody(entity.getBody());
        value.setState(entity.getState());
        value.setEdited(entity.isEdited());
        value.setVersion(entity.getVersion());
        value.setClientOperationId(entity.getClientOperationId());
        value.setRequestHash(entity.getRequestHash());
        value.setPublishedAt(entity.getPublishedAt());
        value.setCreatedAt(entity.getCreatedAt());
        value.setUpdatedAt(entity.getUpdatedAt());
        return value;
    }

    public static CommentEntity toEntity(Comment value) {
        if (value == null) return null;
        CommentEntity entity = new CommentEntity();
        entity.setId(value.getId());
        entity.setPostId(value.getPostId());
        entity.setParentId(value.getParentId());
        entity.setAuthorId(value.getAuthorId());
        entity.setBody(value.getBody());
        entity.setState(value.getState());
        entity.setVersion(value.getVersion());
        entity.setClientOperationId(value.getClientOperationId());
        entity.setRequestHash(value.getRequestHash());
        entity.setCreatedAt(value.getCreatedAt());
        entity.setUpdatedAt(value.getUpdatedAt());
        return entity;
    }

    public static Comment toDomain(CommentEntity entity) {
        if (entity == null) return null;
        Comment value = new Comment();
        value.setId(entity.getId());
        value.setPostId(entity.getPostId());
        value.setParentId(entity.getParentId());
        value.setAuthorId(entity.getAuthorId());
        value.setBody(entity.getBody());
        value.setState(entity.getState());
        value.setVersion(entity.getVersion());
        value.setClientOperationId(entity.getClientOperationId());
        value.setRequestHash(entity.getRequestHash());
        value.setCreatedAt(entity.getCreatedAt());
        value.setUpdatedAt(entity.getUpdatedAt());
        return value;
    }

    public static ReactionEntity toEntity(Reaction value) {
        if (value == null) return null;
        ReactionEntity entity = new ReactionEntity();
        entity.setId(value.getId());
        entity.setPostId(value.getPostId());
        entity.setUserId(value.getUserId());
        entity.setReactionType(value.getReactionType());
        entity.setUpdatedAt(value.getUpdatedAt());
        return entity;
    }

    public static Reaction toDomain(ReactionEntity entity) {
        if (entity == null) return null;
        Reaction value = new Reaction();
        value.setId(entity.getId());
        value.setPostId(entity.getPostId());
        value.setUserId(entity.getUserId());
        value.setReactionType(entity.getReactionType());
        value.setUpdatedAt(entity.getUpdatedAt());
        return value;
    }

    public static SavedPostEntity toEntity(SavedPost value) {
        if (value == null) return null;
        SavedPostEntity entity = new SavedPostEntity();
        entity.setId(value.getId());
        entity.setUserId(value.getUserId());
        entity.setPostId(value.getPostId());
        entity.setCreatedAt(value.getCreatedAt());
        return entity;
    }

    public static SavedPost toDomain(SavedPostEntity entity) {
        if (entity == null) return null;
        SavedPost value = new SavedPost();
        value.setId(entity.getId());
        value.setUserId(entity.getUserId());
        value.setPostId(entity.getPostId());
        value.setCreatedAt(entity.getCreatedAt());
        return value;
    }

    public static HiddenPostEntity toEntity(HiddenPost value) {
        if (value == null) return null;
        HiddenPostEntity entity = new HiddenPostEntity();
        entity.setId(value.getId());
        entity.setUserId(value.getUserId());
        entity.setPostId(value.getPostId());
        entity.setReason(value.getReason());
        entity.setCreatedAt(value.getCreatedAt());
        return entity;
    }

    public static HiddenPost toDomain(HiddenPostEntity entity) {
        if (entity == null) return null;
        HiddenPost value = new HiddenPost();
        value.setId(entity.getId());
        value.setUserId(entity.getUserId());
        value.setPostId(entity.getPostId());
        value.setReason(entity.getReason());
        value.setCreatedAt(entity.getCreatedAt());
        return value;
    }

    public static PostAudienceEntity toEntity(PostAudience value) {
        if (value == null) return null;
        PostAudienceEntity entity = new PostAudienceEntity();
        entity.setId(value.getId());
        entity.setPostId(value.getPostId());
        entity.setAudienceType(value.getAudienceType());
        return entity;
    }

    public static PostAudience toDomain(PostAudienceEntity entity) {
        if (entity == null) return null;
        PostAudience value = new PostAudience();
        value.setId(entity.getId());
        value.setPostId(entity.getPostId());
        value.setAudienceType(entity.getAudienceType());
        return value;
    }

    public static RepostReferenceEntity toEntity(RepostReference value) {
        if (value == null) return null;
        RepostReferenceEntity entity = new RepostReferenceEntity();
        entity.setId(value.getId());
        entity.setRepostPostId(value.getRepostPostId());
        entity.setSourcePostId(value.getSourcePostId());
        return entity;
    }

    public static RepostReference toDomain(RepostReferenceEntity entity) {
        if (entity == null) return null;
        RepostReference value = new RepostReference();
        value.setId(entity.getId());
        value.setRepostPostId(entity.getRepostPostId());
        value.setSourcePostId(entity.getSourcePostId());
        return value;
    }

    public static OutboxEventEntity toEntity(OutboxEvent value) {
        if (value == null) return null;
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setId(value.getId());
        entity.setRoutingKey(value.getRoutingKey());
        entity.setEnvelope(value.getEnvelope());
        entity.setOccurredAt(value.getOccurredAt());
        entity.setLeaseUntil(value.getLeaseUntil());
        entity.setSentAt(value.getSentAt());
        entity.setAttempts(value.getAttempts());
        return entity;
    }

    public static OutboxEvent toDomain(OutboxEventEntity entity) {
        if (entity == null) return null;
        OutboxEvent value = new OutboxEvent();
        value.setId(entity.getId());
        value.setRoutingKey(entity.getRoutingKey());
        value.setEnvelope(entity.getEnvelope());
        value.setOccurredAt(entity.getOccurredAt());
        value.setLeaseUntil(entity.getLeaseUntil());
        value.setSentAt(entity.getSentAt());
        value.setAttempts(entity.getAttempts());
        return value;
    }

    public static ProcessedEventEntity toEntity(ProcessedEvent value) {
        if (value == null) return null;
        ProcessedEventEntity entity = new ProcessedEventEntity();
        entity.setEventId(value.getEventId());
        entity.setEventType(value.getEventType());
        entity.setProcessedAt(value.getProcessedAt());
        return entity;
    }

    public static ProcessedEvent toDomain(ProcessedEventEntity entity) {
        if (entity == null) return null;
        ProcessedEvent value = new ProcessedEvent();
        value.setEventId(entity.getEventId());
        value.setEventType(entity.getEventType());
        value.setProcessedAt(entity.getProcessedAt());
        return value;
    }
}
