package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.ChannelPreference;
import com.aresa.core.port.out.ChannelPreferenceStore;

public interface ChannelPreferenceRepository extends JpaRepository<ChannelPreference, UUID>, ChannelPreferenceStore {
}
