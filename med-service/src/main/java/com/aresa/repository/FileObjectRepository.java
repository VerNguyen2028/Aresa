package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.FileObject;

public interface FileObjectRepository extends JpaRepository<FileObject, UUID> {
}
