package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cấu hình kênh nhận của thành viên (NOT-X03). Cảnh báo bảo mật không cho tắt. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelPreference {
    private UUID id;

    private UUID accountId;

    private String groupName;

    @Builder.Default
    private boolean enabled = true;

    private Long version;
}
