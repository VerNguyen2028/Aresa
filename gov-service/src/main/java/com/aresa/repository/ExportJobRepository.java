package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ExportJob;

public interface ExportJobRepository extends JpaRepository<ExportJob, UUID> {
}
