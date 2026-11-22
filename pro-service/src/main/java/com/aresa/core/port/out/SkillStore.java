package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Skill;

public interface SkillStore {

    <S extends Skill> S save(S entity);

    Optional<Skill> findById(UUID id);

    void delete(Skill entity);

    List<Skill> findByAccountIdOrderBySortOrderAsc(UUID accountId);

    long countByAccountId(UUID accountId);

    boolean existsByAccountIdAndNameNorm(UUID accountId, String nameNorm);
}
