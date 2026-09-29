package com.aresa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.BlockEdge;

public interface BlockEdgeRepository
        extends JpaRepository<BlockEdge, String> {

    boolean existsByBlockerIdAndBlockedUserId(
            String blockerId,
            String blockedUserId
    );

    Optional<BlockEdge>
    findByBlockerIdAndBlockedUserId(
            String blockerId,
            String blockedUserId
    );
}