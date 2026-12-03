package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Skill;

public interface SkillRepository extends JpaRepository<Skill, UUID> {
    List<Skill> findByAccountIdOrderBySortOrderAsc(UUID accountId);

    long countByAccountId(UUID accountId);

    Optional<Skill> findByAccountIdAndNameNorm(UUID accountId, String nameNorm);

    boolean existsByAccountIdAndNameNorm(UUID accountId, String nameNorm);
}
