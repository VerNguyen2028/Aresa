package com.aresa.core.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aresa.core.model.FeaturedReference;

public interface FeaturedStore {

    <S extends FeaturedReference> S save(S entity);

    Optional<FeaturedReference> findById(UUID id);

    void delete(FeaturedReference entity);

    List<FeaturedReference> findByAccountIdOrderBySortOrderAsc(UUID accountId);

    long countByAccountId(UUID accountId);
}
