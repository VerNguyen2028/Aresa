package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Tùy chọn thông báo thay đổi hồ sơ (SFS-PRO-PRO-13). Mặc định BẬT. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileChangePreference {
    private UUID accountId;

    @Builder.Default
    private boolean notifyEnabled = true;
}
