package com.aresa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.ChannelPreference;

public interface ChannelPreferenceRepository extends JpaRepository<ChannelPreference, UUID> {
    List<ChannelPreference> findByAccountId(UUID accountId);

    Optional<ChannelPreference> findByAccountIdAndGroupName(UUID accountId, String groupName);
}
