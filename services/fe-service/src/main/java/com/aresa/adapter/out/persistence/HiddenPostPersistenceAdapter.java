package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.HiddenPostRepository;
import com.aresa.application.port.out.HiddenPostStore;
import com.aresa.domain.HiddenPost;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class HiddenPostPersistenceAdapter implements HiddenPostStore {
    private final HiddenPostRepository hiddenPosts;

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUserIdAndPostId(String userId, String postId) {
        return hiddenPosts.existsByUserIdAndPostId(userId, postId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HiddenPost> findByUserIdAndPostId(String userId, String postId) {
        return hiddenPosts.findByUserIdAndPostId(userId, postId).map(PersistenceMapper::toDomain);
    }

    @Override
    public HiddenPost save(HiddenPost hiddenPost) {
        return PersistenceMapper.toDomain(hiddenPosts.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(hiddenPost)))));
    }
}
