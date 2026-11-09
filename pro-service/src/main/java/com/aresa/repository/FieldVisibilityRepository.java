package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.FieldVisibility;

public interface FieldVisibilityRepository extends JpaRepository<FieldVisibility, UUID> {
    List<FieldVisibility> findByAccountId(UUID accountId);

    Optional<FieldVisibility> findByAccountIdAndFieldName(UUID accountId, String fieldName);
}
