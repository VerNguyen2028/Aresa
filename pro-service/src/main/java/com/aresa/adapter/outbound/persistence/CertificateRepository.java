package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Certificate;
import com.aresa.core.port.out.CertificateStore;

public interface CertificateRepository extends JpaRepository<Certificate, UUID>, CertificateStore {
}
