package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.PostAudienceStore;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.domain.PostAudience;

public interface PostAudienceRepository
        extends JpaRepository<PostAudience, String>, PostAudienceStore {

    Optional<PostAudience> findByPostId(String postId);

    void deleteByPostId(String postId);
}