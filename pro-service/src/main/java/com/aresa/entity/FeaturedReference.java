package com.aresa.entity;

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

/** Mục nổi bật Featured thuộc PRO (SFS-PRO-PRO-10). Tối đa 10 mục/hồ sơ, lưu reference không copy nội dung. */
@Entity
@Table(name = "featured")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeaturedReference {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    /** POST | LINK | FILE */
    @Column(length = 16, nullable = false)
    private String type;

    @Column(name = "post_id")
    private UUID postId;

    @Column(length = 2048)
    private String url;

    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "sort_order")
    @Builder.Default
    private int sortOrder = 0;
}
