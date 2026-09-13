package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ProfileChangePreference;

public interface ProfileChangePreferenceRepository extends JpaRepository<ProfileChangePreference, UUID> {
}
