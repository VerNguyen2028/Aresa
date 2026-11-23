package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.HiddenPostEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HiddenPostRepository extends JpaRepository<HiddenPostEntity, String> {
    boolean existsByUserIdAndPostId(String userId, String postId);
    Optional<HiddenPostEntity> findByUserIdAndPostId(String userId, String postId);
}
