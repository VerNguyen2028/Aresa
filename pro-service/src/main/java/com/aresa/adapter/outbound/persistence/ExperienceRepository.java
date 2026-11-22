package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Experience;
import com.aresa.core.port.out.ExperienceStore;

public interface ExperienceRepository extends JpaRepository<Experience, UUID>, ExperienceStore {
}
