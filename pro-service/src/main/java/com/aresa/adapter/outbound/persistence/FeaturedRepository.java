package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.FeaturedReference;
import com.aresa.core.port.out.FeaturedStore;

public interface FeaturedRepository extends JpaRepository<FeaturedReference, UUID>, FeaturedStore {
}
