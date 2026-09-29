package com.aresa.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.entity.PostAudience;

public interface PostAudienceRepository
        extends JpaRepository<PostAudience, String> {

    Optional<PostAudience> findByPostId(String postId);

    void deleteByPostId(String postId);
}