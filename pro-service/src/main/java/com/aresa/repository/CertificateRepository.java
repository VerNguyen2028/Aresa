package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Certificate;

public interface CertificateRepository extends JpaRepository<Certificate, UUID> {
    List<Certificate> findByAccountId(UUID accountId);
}
