package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.FieldVisibility;
import com.aresa.core.port.out.FieldVisibilityStore;

public interface FieldVisibilityRepository extends JpaRepository<FieldVisibility, UUID>, FieldVisibilityStore {
}
