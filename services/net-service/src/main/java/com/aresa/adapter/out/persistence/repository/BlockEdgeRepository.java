package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.BlockStore;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.adapter.out.persistence.entity.BlockEdge;

public interface BlockEdgeRepository
        extends JpaRepository<BlockEdge, String>, BlockStore {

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