package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.ProfileChangePreference;
import com.aresa.core.port.out.ProfileChangePreferenceStore;

public interface ProfileChangePreferenceRepository extends JpaRepository<ProfileChangePreference, UUID>, ProfileChangePreferenceStore {
}
