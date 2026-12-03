package com.aresa.adapter.outbound.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Skill;
import com.aresa.core.port.out.SkillStore;

public interface SkillRepository extends JpaRepository<Skill, UUID>, SkillStore {

    Optional<Skill> findByAccountIdAndNameNorm(UUID accountId, String nameNorm);

}
