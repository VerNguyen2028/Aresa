package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Education;

public interface EducationRepository extends JpaRepository<Education, UUID> {
    List<Education> findByAccountId(UUID accountId);
}
