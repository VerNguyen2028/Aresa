package com.aresa.med.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjectVersionJpa extends JpaRepository<ObjectVersionEntity, UUID> {
    long countByFileObject_Id(UUID fileId);
}
