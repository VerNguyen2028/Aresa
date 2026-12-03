package com.aresa.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cấu hình kênh nhận của thành viên (NOT-X03). Cảnh báo bảo mật không cho tắt. */
@Entity
@Table(name = "channel_preferences",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "group_name"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelPreference {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "group_name", length = 64, nullable = false)
    private String groupName;

    @Builder.Default
    private boolean enabled = true;

    @Version
    private Long version;
}
