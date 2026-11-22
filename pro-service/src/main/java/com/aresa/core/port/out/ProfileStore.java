package com.aresa.core.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.Profile;

public interface ProfileStore {

    <S extends Profile> S save(S entity);

    Optional<Profile> findById(UUID id);
}
