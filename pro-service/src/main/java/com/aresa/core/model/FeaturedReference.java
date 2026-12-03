package com.aresa.core.model;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Mục nổi bật Featured thuộc PRO (SFS-PRO-PRO-10). Tối đa 10 mục/hồ sơ, lưu reference không copy nội dung. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeaturedReference {
    private UUID id;

    private UUID accountId;

    /** POST | LINK | FILE */
    private String type;

    private UUID postId;

    private String url;

    private UUID fileId;

    @Builder.Default
    private int sortOrder = 0;
}
