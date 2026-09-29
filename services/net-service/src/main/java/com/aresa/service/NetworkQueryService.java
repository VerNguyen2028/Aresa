package com.aresa.service;

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import com.aresa.exception.ForbiddenException;
import com.aresa.entity.Connection;

import org.springframework.stereotype.Service;

import com.aresa.repository.BlockEdgeRepository;
import com.aresa.repository.ConnectionRepository;
import com.aresa.repository.FollowEdgeRepository;
import com.aresa.entity.TargetType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NetworkQueryService {

    private final ConnectionRepository connectionRepository;

    private final FollowEdgeRepository followRepository;

    private final BlockEdgeRepository blockRepository;

    private void checkNoBlock(String a, String b) {
        if (blockRepository.existsByBlockerIdAndBlockedUserId(a, b)
                || blockRepository.existsByBlockerIdAndBlockedUserId(b, a)) {
            throw new ForbiddenException("Không thể truy vấn do quan hệ chặn");
        }
    }

    public long connectionCount(String currentUserId, String targetUserId) {
        if (!currentUserId.equals(targetUserId)) checkNoBlock(currentUserId, targetUserId);
        return connectionRepository.findAllByUser(targetUserId).size();
    }

    public List<String> mutualConnections(String currentUserId, String targetUserId) {
        if (currentUserId.equals(targetUserId)) return List.of();
        checkNoBlock(currentUserId, targetUserId);
        Set<String> mine = new HashSet<>();
        for (Connection c : connectionRepository.findAllByUser(currentUserId)) {
            mine.add(c.getUserLowId().equals(currentUserId) ? c.getUserHighId() : c.getUserLowId());
        }
        return connectionRepository.findAllByUser(targetUserId).stream()
                .map(c -> c.getUserLowId().equals(targetUserId) ? c.getUserHighId() : c.getUserLowId())
                .filter(mine::contains).sorted().toList();
    }

    public Map<String, Object> relationship(
            String currentUserId,
            String targetUserId) {

        String low =
                currentUserId.compareTo(targetUserId) <= 0
                        ? currentUserId
                        : targetUserId;

        String high =
                currentUserId.compareTo(targetUserId) <= 0
                        ? targetUserId
                        : currentUserId;

        boolean connected =
                connectionRepository
                        .existsByUserLowIdAndUserHighId(
                                low,
                                high
                        );

        boolean following =
                followRepository
                        .existsByFollowerIdAndTargetTypeAndTargetId(
                                currentUserId,
                                TargetType.USER,
                                targetUserId
                        );

        boolean blocked =
                blockRepository
                        .existsByBlockerIdAndBlockedUserId(
                                currentUserId,
                                targetUserId
                        )
                ||
                blockRepository
                        .existsByBlockerIdAndBlockedUserId(
                                targetUserId,
                                currentUserId
                        );

        return Map.of(
                "targetUserId", targetUserId,
                "connected", connected,
                "following", following,
                "blocked", blocked
        );
    }
}