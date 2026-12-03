package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Profile;
import com.aresa.core.port.out.ProfileStore;

public interface ProfileRepository extends JpaRepository<Profile, UUID>, ProfileStore {
}
