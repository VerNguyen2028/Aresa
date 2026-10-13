package com.aresa.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.entity.Connection;

public interface ConnectionRepository
        extends JpaRepository<Connection, String> {

    boolean existsByUserLowIdAndUserHighId(
            String userLowId,
            String userHighId
    );

    @Query("SELECT c FROM Connection c WHERE c.userLowId = :userId OR c.userHighId = :userId "
            + "ORDER BY c.createdAt DESC, c.id DESC")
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

    java.util.Optional<Connection> findByUserLowIdAndUserHighId(
            String userLowId,
            String userHighId
    );

    @Query("SELECT COUNT(c) FROM Connection c WHERE c.userLowId = :userId OR c.userHighId = :userId")
    long countByUser(@Param("userId") String userId);

    /** Chỉ lấy ID người kia, không nạp entity (dùng cho mutual connections). */
    @Query("""
        SELECT CASE WHEN c.userLowId = :userId THEN c.userHighId ELSE c.userLowId END
        FROM Connection c
        WHERE c.userLowId = :userId OR c.userHighId = :userId
    """)
    List<String> findConnectedUserIds(@Param("userId") String userId);
}
