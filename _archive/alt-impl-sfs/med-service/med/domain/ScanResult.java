package com.aresa.med.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "scan_results")
@Getter @Setter @NoArgsConstructor
public class ScanResult {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ScanVerdict verdict;

    @Column(length = 200)
    private String detail;

    @Column(name = "scanned_at", nullable = false)
    private Instant scannedAt;

    @PrePersist
    void prePersist() { scannedAt = Instant.now(); }
}
