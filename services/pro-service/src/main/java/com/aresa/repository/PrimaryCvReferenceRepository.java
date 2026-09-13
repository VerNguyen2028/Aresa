package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.PrimaryCvReference;

public interface PrimaryCvReferenceRepository extends JpaRepository<PrimaryCvReference, UUID> {
}
