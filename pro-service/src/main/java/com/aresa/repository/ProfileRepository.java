package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {
}
