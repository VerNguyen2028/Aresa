package com.aresa.core.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.ProfileChangePreference;

public interface ProfileChangePreferenceStore {

    <S extends ProfileChangePreference> S save(S entity);

    Optional<ProfileChangePreference> findById(UUID id);
}
