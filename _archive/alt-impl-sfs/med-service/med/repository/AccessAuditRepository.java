package com.aresa.med.repository;

import com.aresa.med.domain.AccessAudit;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessAuditRepository extends JpaRepository<AccessAudit, UUID> {}
