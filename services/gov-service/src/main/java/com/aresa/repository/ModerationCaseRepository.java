package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ModerationCase;

public interface ModerationCaseRepository extends JpaRepository<ModerationCase, UUID> {
}
