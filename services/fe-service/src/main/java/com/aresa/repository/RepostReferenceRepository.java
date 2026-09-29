package com.aresa.repository;

import com.aresa.entity.RepostReference;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepostReferenceRepository extends JpaRepository<RepostReference, String> {
    Optional<RepostReference> findByRepostPostId(String repostPostId);
}
