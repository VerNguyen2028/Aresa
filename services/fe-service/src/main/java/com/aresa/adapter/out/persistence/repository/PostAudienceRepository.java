package com.aresa.adapter.out.persistence.repository;

import com.aresa.adapter.out.persistence.entity.PostAudienceEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostAudienceRepository extends JpaRepository<PostAudienceEntity, String> {
    Optional<PostAudienceEntity> findByPostId(String postId);
    void deleteByPostId(String postId);
}
