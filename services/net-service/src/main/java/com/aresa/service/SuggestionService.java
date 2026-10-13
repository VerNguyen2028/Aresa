package com.aresa.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.dto.SuggestionResponse;
import com.aresa.entity.Connection;
import com.aresa.entity.HiddenConnectionSuggestion;
import com.aresa.entity.InvitationStatus;
import com.aresa.exception.BadRequestException;
import com.aresa.repository.BlockEdgeRepository;
import com.aresa.repository.ConnectionInvitationRepository;
import com.aresa.repository.ConnectionRepository;
import com.aresa.repository.HiddenConnectionSuggestionRepository;

import lombok.RequiredArgsConstructor;

/**
 * UC-NET-12 / UC-NET-13.
 * NET giữ quyền lọc cuối: loại người đã kết nối, bị chặn (hai chiều), đã ẩn, đang có lời mời chờ.
 * Việc xếp hạng bằng AI chưa có hợp đồng được duyệt (AI lỗi → trả rỗng/fallback đã duyệt), nên ở đây
 * chỉ sinh ứng viên cục bộ từ bạn chung; AI có thể thay bước xếp hạng sau mà không đổi bộ lọc.
 */
@Service
@RequiredArgsConstructor
public class SuggestionService {

    private static final int MAX_FRIENDS_SCANNED = 200;

    private final ConnectionRepository connections;
    private final BlockEdgeRepository blocks;
    private final ConnectionInvitationRepository invitations;
    private final HiddenConnectionSuggestionRepository hidden;
    private final JdbcTemplate jdbc;

    /** PUT desired-state, idempotent: retry không tạo bản ghi thứ hai; không tạo BlockEdge. */
    @Transactional
    public void hide(String userId, String targetUserId, String feedback) {
        if (userId == null || userId.isBlank() || targetUserId == null || targetUserId.isBlank()
                || userId.equals(targetUserId)) {
            throw new BadRequestException("Cặp userId không hợp lệ");
        }
        jdbc.update("""
            INSERT INTO hidden_connection_suggestions(id, user_id, target_user_id, feedback, created_at)
            VALUES (?, ?, ?, ?, now())
            ON CONFLICT (user_id, target_user_id)
            DO UPDATE SET feedback = COALESCE(EXCLUDED.feedback, hidden_connection_suggestions.feedback)
            """, java.util.UUID.randomUUID().toString(), userId, targetUserId, feedback);
    }

    @Transactional(readOnly = true)
    public List<SuggestionResponse> suggestions(String userId, int limit) {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("Principal không hợp lệ");
        }
        if (limit < 1 || limit > 50) {
            throw new BadRequestException("limit thuộc [1,50]");
        }
        List<String> friends = connections.findAllByUser(userId).stream()
                .map(c -> other(c, userId)).toList();
        Set<String> mine = new HashSet<>(friends);
        Set<String> hiddenIds = new HashSet<>();
        for (HiddenConnectionSuggestion h : hidden.findByUserId(userId)) {
            hiddenIds.add(h.getTargetUserId());
        }
        Map<String, Integer> mutualCount = new HashMap<>();
        for (String friend : friends.stream().limit(MAX_FRIENDS_SCANNED).toList()) {
            for (Connection c : connections.findAllByUser(friend)) {
                String candidate = other(c, friend);
                if (!candidate.equals(userId) && !mine.contains(candidate)
                        && !hiddenIds.contains(candidate)) {
                    mutualCount.merge(candidate, 1, Integer::sum);
                }
            }
        }
        List<String> ranked = new ArrayList<>(mutualCount.keySet());
        ranked.sort(Comparator.<String>comparingInt(mutualCount::get).reversed()
                .thenComparing(Comparator.naturalOrder()));
        List<SuggestionResponse> result = new ArrayList<>();
        for (String candidate : ranked) {
            if (result.size() >= limit) break;
            boolean blocked = blocks.existsByBlockerIdAndBlockedUserId(userId, candidate)
                    || blocks.existsByBlockerIdAndBlockedUserId(candidate, userId);
            boolean pending = invitations.countBetweenUsers(userId, candidate,
                    InvitationStatus.PENDING) > 0;
            if (!blocked && !pending) {
                result.add(new SuggestionResponse(candidate, "MUTUAL_CONNECTIONS"));
            }
        }
        return result;
    }

    private static String other(Connection c, String viewer) {
        return viewer.equals(c.getUserLowId()) ? c.getUserHighId() : c.getUserLowId();
    }
}
