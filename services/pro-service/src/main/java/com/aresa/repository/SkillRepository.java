package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Skill;

public interface SkillRepository extends JpaRepository<Skill, UUID> {
    List<Skill> findByUserIdOrderBySortOrderAsc(UUID userId);

    long countByUserId(UUID userId);

    Optional<Skill> findByUserIdAndNameNorm(UUID userId, String nameNorm);

    boolean existsByUserIdAndNameNorm(UUID userId, String nameNorm);
}
