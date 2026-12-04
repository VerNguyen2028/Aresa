package com.aresa.adapter.out.persistence.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.adapter.out.persistence.entity.Connection;

public interface ConnectionRepository extends JpaRepository<Connection, String> {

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

}