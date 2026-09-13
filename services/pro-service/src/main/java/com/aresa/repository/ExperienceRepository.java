package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Experience;

public interface ExperienceRepository extends JpaRepository<Experience, UUID> {
    List<Experience> findByUserIdOrderByStartDateDesc(UUID userId);

    List<Experience> findByOrganizationIdAndCurrentTrue(UUID organizationId);
}
