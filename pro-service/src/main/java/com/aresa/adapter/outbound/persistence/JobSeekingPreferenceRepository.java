package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.JobSeekingPreference;
import com.aresa.core.port.out.JobSeekingPreferenceStore;

public interface JobSeekingPreferenceRepository extends JpaRepository<JobSeekingPreference, UUID>, JobSeekingPreferenceStore {
}
