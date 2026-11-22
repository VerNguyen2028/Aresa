package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Quyền hiển thị từng trường hồ sơ (SFS-PRO-PRO-11). PUBLIC | CONNECTIONS | SELF. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldVisibility {
    private UUID id;

    private UUID accountId;

    private String fieldName;

    /** PUBLIC | CONNECTIONS | SELF */
    private String level;

    @Builder.Default
    private long visibilityVersion = 1L;
}
