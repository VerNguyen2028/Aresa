package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.AccountEnforcement;

public interface AccountEnforcementRepository extends JpaRepository<AccountEnforcement, UUID> {
}
