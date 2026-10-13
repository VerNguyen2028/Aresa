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
    private final InvitationPairLockService pairLock;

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

    /** CT-NET BatchRelationshipFacts: owner NET supplies live, non-cached facts. */
    @org.springframework.transaction.annotation.Transactional(readOnly = true,
            isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public List<com.aresa.dto.RelationshipFact> relationships(
            String viewerId, List<String> targetIds) {
        if (viewerId == null || viewerId.isBlank() || targetIds == null
                || targetIds.isEmpty() || targetIds.size() > 100
                || targetIds.stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new com.aresa.exception.BadRequestException("viewerId/targetIds không hợp lệ (1..100)");
        }
        return targetIds.stream().distinct()
                .map(id -> relationshipFact(viewerId, id)).toList();
    }

    private com.aresa.dto.RelationshipFact relationshipFact(String viewerId, String targetId) {
        // There is no relationship edge from a user to themselves.
        if (viewerId.equals(targetId)) {
            return new com.aresa.dto.RelationshipFact(targetId,
                    new com.aresa.dto.CanonicalPair(viewerId, viewerId),
                    false, false, false, 1L);
        }
        String low = InvitationPairLockService.low(viewerId, targetId);
        String high = InvitationPairLockService.high(viewerId, targetId);
        boolean blocked = blockRepository.existsByBlockerIdAndBlockedUserId(viewerId, targetId)
                || blockRepository.existsByBlockerIdAndBlockedUserId(targetId, viewerId);
        // No sensitive metadata escapes; the FE authorizes bodies at its own boundary.
        return new com.aresa.dto.RelationshipFact(targetId,
                new com.aresa.dto.CanonicalPair(low, high),
                connectionRepository.existsByUserLowIdAndUserHighId(low, high),
                blocked,
                followRepository.existsByFollowerIdAndTargetTypeAndTargetId(
                        viewerId, TargetType.USER, targetId),
                pairLock.currentVersion(viewerId, targetId));
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true,
            isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Map<String, Object> relationship(String currentUserId, String targetUserId) {
        if (currentUserId == null || currentUserId.isBlank() ||
                targetUserId == null || targetUserId.isBlank()) {
            throw new com.aresa.exception.BadRequestException("userId không hợp lệ");
        }
        var fact = relationshipFact(currentUserId, targetUserId);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("targetUserId", fact.targetUserId());
        result.put("connected", fact.connected());
        result.put("following", fact.following());
        result.put("blocked", fact.blocked());
        result.put("version", Long.toString(fact.version()));
        // UC-NET-10: mức độ quan hệ 1 / 2 / 3 (3 = 3+). Không trả khi bị chặn để không lộ quan hệ.
        if (!fact.blocked() && !currentUserId.equals(targetUserId)) {
            int degree = fact.connected() ? 1
                    : (mutualConnections(currentUserId, targetUserId).isEmpty() ? 3 : 2);
            result.put("degree", degree);
        }
        return result;
    }
}
