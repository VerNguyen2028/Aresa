package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.RepostReferenceStore;
import com.aresa.domain.RepostReference;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepostReferenceRepository extends JpaRepository<RepostReference, String>, RepostReferenceStore {
    Optional<RepostReference> findByRepostPostId(String repostPostId);
}
