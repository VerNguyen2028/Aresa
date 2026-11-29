package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.SavedPostRepository;
import com.aresa.application.port.out.SavedPostStore;
import com.aresa.domain.SavedPost;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class SavedPostPersistenceAdapter implements SavedPostStore {
    private final SavedPostRepository savedPosts;

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUserIdAndPostId(String userId, String postId) {
        return savedPosts.existsByUserIdAndPostId(userId, postId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SavedPost> findByUserIdAndPostId(String userId, String postId) {
        return savedPosts.findByUserIdAndPostId(userId, postId).map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedPost> findByUserIdOrderByCreatedAtDesc(String userId) {
        return savedPosts.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(PersistenceMapper::toDomain).toList();
    }

    @Override
    public SavedPost save(SavedPost savedPost) {
        return PersistenceMapper.toDomain(savedPosts.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(savedPost)))));
    }

    @Override
    public void delete(SavedPost savedPost) {
        savedPosts.delete(Objects.requireNonNull(
                PersistenceMapper.toEntity(Objects.requireNonNull(savedPost))));
    }
}
