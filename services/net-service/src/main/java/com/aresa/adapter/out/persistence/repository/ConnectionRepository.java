package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.ConnectionStore;

import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.adapter.out.persistence.entity.Connection;

public interface ConnectionRepository
        extends JpaRepository<Connection, String>, ConnectionStore {

    boolean existsByUserLowIdAndUserHighId(
            String userLowId,
            String userHighId
    );

    @Query("SELECT c FROM Connection c WHERE c.userLowId = :userId OR c.userHighId = :userId")
    Page<Connection> findPageByUser(@Param("userId") String userId, Pageable pageable);

    @Query("""
        SELECT c
        FROM Connection c
        WHERE c.userLowId = :userId
           OR c.userHighId = :userId
        ORDER BY c.createdAt DESC
    """)
    List<Connection> findAllByUser(
            @Param("userId") String userId
    );

    @Override default java.util.Optional<Connection> findConnectionById(String id) {
        return findById(Objects.requireNonNull(id));
    }

    @Override default Connection saveConnection(Connection connection) {
        return saveAndFlush(Objects.requireNonNull(connection));
    }

    @Override default void deleteConnection(Connection connection) {
        delete(Objects.requireNonNull(connection));
    }

    @Override default void flushConnections() {
        flush();
    }
}