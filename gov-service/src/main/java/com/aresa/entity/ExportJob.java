package com.aresa.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** RequestReportExport / GetExportStatus (CT-GOV mục 13). */
@Entity
@Table(name = "export_job")
@Getter
@Setter
@NoArgsConstructor
public class ExportJob {

    @Id
    @UuidGenerator
    private UUID id; // = exportId

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private ExportFormat format;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ExportState state = ExportState.QUEUED;

    /** Gắn khi export xong và đã upload file kết quả qua MED (chưa làm trong MVP). */
    @Column(name = "usage_id")
    private UUID usageId;

    @Column(name = "requested_by", nullable = false)
    private UUID requestedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
