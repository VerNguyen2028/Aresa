package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kỹ năng thuộc PRO (SFS-PRO-PRO-07). Tối đa 50 kỹ năng/hồ sơ, tên chuẩn hóa unique trong hồ sơ. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Skill {
    private UUID id;

    private UUID accountId;

    private String name;

    private String nameNorm;

    @Builder.Default
    private int sortOrder = 0;

    @Builder.Default
    private int endorseCount = 0;
}
