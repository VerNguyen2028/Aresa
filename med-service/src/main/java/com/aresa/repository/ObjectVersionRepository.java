package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ObjectVersion;

public interface ObjectVersionRepository extends JpaRepository<ObjectVersion, UUID> {

    List<ObjectVersion> findByFileObject_IdOrderByVersionNoDesc(UUID fileId);
}
