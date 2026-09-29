package com.aresa.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.aresa.exception.BadRequestException;
import java.util.Objects;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.entity.Connection;
import com.aresa.exception.ForbiddenException;
import com.aresa.exception.ResourceNotFoundException;
import com.aresa.repository.ConnectionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConnectionService {

    private final ConnectionRepository connectionRepository;
    private final InvitationPairLockService pairLock;

    @PersistenceContext
    private EntityManager entityManager;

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

        Connection connection =
                connectionRepository
                        .findById(
                                Objects.requireNonNull(
                                        connectionId
                                )
                        )
                        .orElseThrow(
                                () ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy kết nối"
                                )
                        );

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
        entityManager.clear();
        Connection fresh = connectionRepository.findById(connectionId)
            .orElseThrow(() -> new ResourceNotFoundException("Kết nối đã bị xóa"));
        connectionRepository.delete(Objects.requireNonNull(fresh));
        connectionRepository.flush();
        pairLock.bumpVersion(fresh.getUserLowId(), fresh.getUserHighId());
        // No ConnectionAccepted on disconnect; other projection event is HOLD.

    }
}