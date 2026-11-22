package com.aresa.core.port.out;

import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.JobSeekingPreference;

public interface JobSeekingPreferenceStore {

    <S extends JobSeekingPreference> S save(S entity);

    Optional<JobSeekingPreference> findById(UUID id);
}
