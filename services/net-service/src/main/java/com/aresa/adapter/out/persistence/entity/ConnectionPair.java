package com.aresa.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Durable lock/version for connection/follow relationship facts. */
@Entity
@Table(name = "connection_pairs", uniqueConstraints =
    @UniqueConstraint(name = "uk_connection_pairs_users", columnNames = {"low_user_id", "high_user_id"}))
@Getter @Setter @NoArgsConstructor
public class ConnectionPair {
    @Id @Column(length = 36) private String id;
    @Column(name = "low_user_id", nullable = false) private String lowUserId;
    @Column(name = "high_user_id", nullable = false) private String highUserId;
    @Column(name = "version", nullable = false) private long version;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
}
