package com.aresa.med.repository;

import com.aresa.med.domain.ScanResult;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanResultRepository extends JpaRepository<ScanResult, UUID> {}
