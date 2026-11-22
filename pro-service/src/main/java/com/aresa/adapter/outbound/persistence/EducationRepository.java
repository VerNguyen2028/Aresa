package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Education;
import com.aresa.core.port.out.EducationStore;

public interface EducationRepository extends JpaRepository<Education, UUID>, EducationStore {
}
