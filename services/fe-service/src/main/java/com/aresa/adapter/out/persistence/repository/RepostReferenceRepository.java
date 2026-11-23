package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.RepostReferenceEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepostReferenceRepository extends JpaRepository<RepostReferenceEntity, String> {
    Optional<RepostReferenceEntity> findByRepostPostId(String repostPostId);
}
