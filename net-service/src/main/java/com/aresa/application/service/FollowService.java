package com.aresa.application.service;

import com.aresa.application.port.in.FollowUseCase;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import com.aresa.application.model.FollowState;
import com.aresa.domain.FollowEdge;
import com.aresa.domain.TargetType;
import com.aresa.application.exception.BadRequestException;
import com.aresa.application.port.out.BlockStore;
import com.aresa.application.port.out.FollowStore;

public class FollowService implements FollowUseCase {

    private final FollowStore followRepository;
    private final BlockStore blockRepository;
    private final com.aresa.application.port.out.InvitationPairLockPort pairLock;
    private final OutboxWriter outbox;

    public FollowService(
            FollowStore followRepository,
            BlockStore blockRepository,
            com.aresa.application.port.out.InvitationPairLockPort pairLock) {
        this(followRepository, blockRepository, pairLock, null);
    }

    public FollowService(
            FollowStore followRepository,
            BlockStore blockRepository,
            com.aresa.application.port.out.InvitationPairLockPort pairLock,
            OutboxWriter outbox) {
        this.followRepository = followRepository;
        this.blockRepository = blockRepository;
        this.pairLock = pairLock;
        this.outbox = outbox;
    }

    @Transactional
    public FollowEdge follow(
            String currentUserId,
            TargetType targetType,
            String targetId) {

        if (currentUserId == null || currentUserId.isBlank()) {
            throw new BadRequestException("currentUserId không hợp lệ");
        }

        Objects.requireNonNull(
                targetType,
                "targetType không được null"
        );

        if (targetId == null || targetId.isBlank()) {
            throw new BadRequestException("targetId không hợp lệ");
        }

        if (targetType == TargetType.USER
                &&
                currentUserId.equals(targetId)) {

            throw new BadRequestException(
                    "Không thể follow chính mình"
            );
        }

        if (targetType == TargetType.COMPANY) {
            pairLock.lockCompanyFollow(currentUserId, targetId);
        }
        if (targetType == TargetType.USER) {
            pairLock.lock(currentUserId, targetId);
            boolean blocked =
                    blockRepository
                            .existsByBlockerIdAndBlockedUserId(
                                    currentUserId,
                                    targetId
                            )
                    ||
                    blockRepository
                            .existsByBlockerIdAndBlockedUserId(
                                    targetId,
                                    currentUserId
                            );

            if (blocked) {
                throw new BadRequestException(
                        "Không thể follow do quan hệ chặn"
                );
            }
        }

        // PUT describes desired state. A retry must return the same edge,
        // without incrementing a counter or flipping the following state.
        var existing = followRepository.findByFollowerIdAndTargetTypeAndTargetId(
                currentUserId, targetType, targetId);
        if (existing.isPresent()) return existing.get();

        FollowEdge edge = new FollowEdge();

        edge.setFollowerId(currentUserId);
        edge.setTargetType(targetType);
        edge.setTargetId(targetId);

        FollowEdge saved = followRepository.saveFollowEdge(edge);
        if (targetType == TargetType.USER) {
            pairLock.bumpVersion(currentUserId, targetId);
            if (outbox != null) {
                Long versionVal = pairLock.currentVersion(currentUserId, targetId);
                long ver = versionVal != null ? Math.max(1L, versionVal) : 1L;
                String edgeId = saved.getId() != null ? saved.getId() : UUID.randomUUID().toString();
                outbox.append("UserFollowed", "network.follow.created.v1",
                        edgeId, ver, edgeId, Map.of(
                            "followerId", currentUserId,
                            "targetId", targetId,
                            "recipientId", targetId,
                            "resourceId", currentUserId,
                            "title", "Có thành viên mới vừa theo dõi bạn trên Aresa"));
            }
        }
        return saved;
    }

    @Transactional
    public void unfollow(
            String currentUserId,
            TargetType targetType,
            String targetId) {

        if (currentUserId == null || currentUserId.isBlank()) {
            throw new BadRequestException("currentUserId không hợp lệ");
        }

        Objects.requireNonNull(
                targetType,
                "targetType không được null"
        );

        if (targetId == null || targetId.isBlank()) {
            throw new BadRequestException("targetId không hợp lệ");
        }

        if (targetType == TargetType.USER) pairLock.lock(currentUserId,targetId);
        else pairLock.lockCompanyFollow(currentUserId,targetId);
        FollowEdge edge = followRepository
                .findByFollowerIdAndTargetTypeAndTargetId(currentUserId, targetType, targetId)
                .orElse(null);
        // DELETE also expresses desired state. Deleting twice succeeds.
        if (edge == null) return;

        followRepository.deleteFollowEdge(Objects.requireNonNull(edge));
        followRepository.flushFollowEdges();
        if (targetType == TargetType.USER) pairLock.bumpVersion(currentUserId,targetId);
    }

    /** Trạng thái đích sau thao tác (UC-NET-09: trả following và counter hiện hành). */
    @Transactional(readOnly = true)
    public FollowState state(String currentUserId, TargetType targetType, String targetId) {
        boolean following = followRepository.existsByFollowerIdAndTargetTypeAndTargetId(
                currentUserId, targetType, targetId);
        long followers = followRepository.countByTargetTypeAndTargetId(targetType, targetId);
        Long version = targetType == TargetType.USER && !currentUserId.equals(targetId)
                ? pairLock.currentVersion(currentUserId, targetId) : null;
        return new FollowState(targetType, targetId, following, followers, version);
    }
}
