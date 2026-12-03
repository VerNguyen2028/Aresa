package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.ChannelPreference;

public interface ChannelPreferenceStore {

    <S extends ChannelPreference> S save(S entity);

    List<ChannelPreference> findByAccountId(UUID accountId);

    Optional<ChannelPreference> findByAccountIdAndGroupName(UUID accountId, String groupName);
}
