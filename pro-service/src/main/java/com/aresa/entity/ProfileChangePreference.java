package com.aresa.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Tùy chọn thông báo thay đổi hồ sơ (SFS-PRO-PRO-13). Mặc định BẬT. */
@Entity
@Table(name = "profile_change_preferences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileChangePreference {
    @Id
    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "notify_enabled")
    @Builder.Default
    private boolean notifyEnabled = true;
}
