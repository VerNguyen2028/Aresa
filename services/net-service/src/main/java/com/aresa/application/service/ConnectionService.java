package com.aresa.application.service;

import com.aresa.application.port.in.ConnectionUseCase;

import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.aresa.application.exception.BadRequestException;
import java.util.Objects;

import org.springframework.transaction.annotation.Transactional;

import com.aresa.domain.Cursor;
import com.aresa.adapter.in.web.dto.ConnectionPageResponse;
import com.aresa.adapter.in.web.dto.ConnectionResponse;
import com.aresa.adapter.out.persistence.entity.Connection;
import com.aresa.application.exception.ForbiddenException;
import com.aresa.application.port.out.ConnectionStore;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConnectionService implements ConnectionUseCase {

    private final ConnectionStore connectionRepository;
    private final com.aresa.application.port.out.InvitationPairLockPort pairLock;

    private final com.aresa.application.port.out.PersistenceContextPort persistenceContext;

    public List<Connection> getConnections(
            String userId) {

        Objects.requireNonNull(
                userId,
                "userId không được null"
        );

        return connectionRepository
                .findAllByUser(userId);
    }

    public Page<Connection> getConnectionsPage(String userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("page >= 0 và size thuộc [1,100]");
        }
        return connectionRepository.findPageByUser(userId, PageRequest.of(page, size));
    }

    /** UC-NET-11: chỉ trong danh sách kết nối của chính principal, cursor (createdAt, id) giảm dần. */
    public ConnectionPageResponse getConnectionsByCursor(String userId, String cursor, int size) {
        if (userId == null || userId.isBlank()) {
            throw new BadRequestException("Principal không hợp lệ");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("size thuộc [1,100]");
        }
        Cursor decoded = Cursor.decode(cursor);
        List<Connection> filtered = connectionRepository.findAllByUser(userId).stream()
                .sorted(Comparator.comparing(
                                (Connection connection) -> Objects.requireNonNull(connection).getCreatedAt())
                        .thenComparing(connection -> Objects.requireNonNull(connection).getId()).reversed())
                .filter(c -> decoded == null || decoded.isAfter(c.getCreatedAt(), c.getId()))
                .limit((long) size + 1)
                .toList();
        boolean more = filtered.size() > size;
        List<Connection> page = more ? filtered.subList(0, size) : filtered;
        String next = more
                ? Cursor.encode(page.get(page.size() - 1).getCreatedAt(), page.get(page.size() - 1).getId())
                : null;
        return new ConnectionPageResponse(
                page.stream().map(c -> ConnectionResponse.from(c, userId)).toList(), next);
    }

    @Transactional
    public void removeConnection(
            String currentUserId,
            String connectionId) {

        Objects.requireNonNull(
                currentUserId,
                "currentUserId không được null"
        );

        Objects.requireNonNull(
                connectionId,
                "connectionId không được null"
        );

        // UC-NET-06 AC03: retry DELETE là no-op. Kết nối đã bị xóa → coi như đã hoàn tất.
        Connection connection = connectionRepository.findConnectionById(connectionId).orElse(null);
        if (connection == null) {
            return;
        }

        boolean owner =
                currentUserId.equals(
                        connection.getUserLowId()
                )
                ||
                currentUserId.equals(
                        connection.getUserHighId()
                );

        if (!owner) {
            throw new ForbiddenException(
                    "Bạn không có quyền xóa kết nối này"
            );
        }

        pairLock.lock(connection.getUserLowId(), connection.getUserHighId());
        // Evict the initial lookup so that the second read sees committed state.
        persistenceContext.clear();
        Connection fresh = connectionRepository.findConnectionById(connectionId).orElse(null);
        if (fresh == null) {
            return; // thao tác cạnh tranh khác đã xóa trước khi ta giữ khóa pair
        }
        connectionRepository.deleteConnection(Objects.requireNonNull(fresh));
        connectionRepository.flushConnections();
        pairLock.bumpVersion(fresh.getUserLowId(), fresh.getUserHighId());
        // No ConnectionAccepted on disconnect; other projection event is HOLD.

    }
}