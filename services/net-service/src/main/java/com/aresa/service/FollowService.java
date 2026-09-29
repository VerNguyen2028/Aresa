package com.aresa.service;

import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.entity.FollowEdge;
import com.aresa.entity.TargetType;
import com.aresa.exception.BadRequestException;
import com.aresa.exception.ConflictException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.BlockEdgeRepository;
import com.aresa.repository.FollowEdgeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowEdgeRepository followRepository;
    private final BlockEdgeRepository blockRepository;
    private final InvitationPairLockService pairLock;

    @Transactional
    public FollowEdge follow(
            String currentUserId,
            TargetType targetType,
            String targetId) {

        Objects.requireNonNull(
                currentUserId,
                "currentUserId không được null"
        );

        Objects.requireNonNull(
                targetType,
                "targetType không được null"
        );

        Objects.requireNonNull(
                targetId,
                "targetId không được null"
        );

        if (targetType == TargetType.USER
                &&
                currentUserId.equals(targetId)) {

            throw new BadRequestException(
                    "Không thể follow chính mình"
            );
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

        if (followRepository
                .existsByFollowerIdAndTargetTypeAndTargetId(
                        currentUserId,
                        targetType,
                        targetId
                )) {

            throw new ConflictException(
                    "Đã follow đối tượng này"
            );
        }

        FollowEdge edge = new FollowEdge();

        edge.setFollowerId(currentUserId);
        edge.setTargetType(targetType);
        edge.setTargetId(targetId);

        FollowEdge saved = followRepository.saveAndFlush(edge);
        if (targetType == TargetType.USER) pairLock.bumpVersion(currentUserId,targetId);
        return saved;
    }

    @Transactional
    public void unfollow(
            String currentUserId,
            TargetType targetType,
            String targetId) {

        Objects.requireNonNull(
                currentUserId,
                "currentUserId không được null"
        );

        Objects.requireNonNull(
                targetType,
                "targetType không được null"
        );

        Objects.requireNonNull(
                targetId,
                "targetId không được null"
        );

        if (targetType == TargetType.USER) pairLock.lock(currentUserId,targetId);
        FollowEdge edge =
                followRepository
                        .findByFollowerIdAndTargetTypeAndTargetId(
                                currentUserId,
                                targetType,
                                targetId
                        )
                        .orElseThrow(
                                () ->
                                new ResourceNotFoundException(
                                        "Chưa follow đối tượng này"
                                )
                        );

        followRepository.delete(Objects.requireNonNull(edge));
        followRepository.flush();
        if (targetType == TargetType.USER) pairLock.bumpVersion(currentUserId,targetId);
    }
}