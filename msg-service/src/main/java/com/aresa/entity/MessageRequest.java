package com.aresa.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Yêu cầu nhắn tin khi chưa được nhắn trực tiếp (SFS-MSG-MSG-07/09). */
@Entity
@Table(name = "message_requests")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRequest {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "from_id", nullable = false)
    private UUID fromId;

    @Column(name = "to_id", nullable = false)
    private UUID toId;

    @Column(length = 500)
    private String intro;

    /** PENDING | ACCEPTED | REJECTED | WITHDRAWN */
    @Column(length = 16)
    @Builder.Default
    private String status = "PENDING";

    private Instant createdAt;
}
