package com.aresa.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.JobSeekingPreference;

public interface JobSeekingPreferenceRepository extends JpaRepository<JobSeekingPreference, UUID> {
}
