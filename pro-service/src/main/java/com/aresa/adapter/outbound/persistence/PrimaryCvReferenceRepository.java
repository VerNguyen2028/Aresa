package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.PrimaryCvReference;
import com.aresa.core.port.out.PrimaryCvReferenceStore;

public interface PrimaryCvReferenceRepository extends JpaRepository<PrimaryCvReference, UUID>, PrimaryCvReferenceStore {
}
