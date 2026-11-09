package com.aresa.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.FeaturedReference;

public interface FeaturedRepository extends JpaRepository<FeaturedReference, UUID> {
    List<FeaturedReference> findByAccountIdOrderBySortOrderAsc(UUID accountId);

    long countByAccountId(UUID accountId);
}
