package com.aresa.application.service;

import com.aresa.application.port.in.FollowUseCase;

import java.util.Objects;

import org.springframework.transaction.annotation.Transactional;

import com.aresa.adapter.in.web.dto.FollowStateResponse;
import com.aresa.adapter.out.persistence.entity.FollowEdge;
import com.aresa.domain.TargetType;
import com.aresa.application.exception.BadRequestException;
import com.aresa.application.port.out.BlockStore;
import com.aresa.application.port.out.FollowStore;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FollowService implements FollowUseCase {

    private final FollowStore followRepository;
    private final BlockStore blockRepository;
    private final com.aresa.application.port.out.InvitationPairLockPort pairLock;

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
        if (targetType == TargetType.USER) pairLock.bumpVersion(currentUserId,targetId);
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
    public FollowStateResponse state(String currentUserId, TargetType targetType, String targetId) {
        boolean following = followRepository.existsByFollowerIdAndTargetTypeAndTargetId(
                currentUserId, targetType, targetId);
        long followers = followRepository.countByTargetTypeAndTargetId(targetType, targetId);
        Long version = targetType == TargetType.USER && !currentUserId.equals(targetId)
                ? pairLock.currentVersion(currentUserId, targetId) : null;
        return new FollowStateResponse(targetType, targetId, following, followers, version);
    }
}
