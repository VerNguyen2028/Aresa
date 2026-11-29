package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.PostAudienceRepository;
import com.aresa.application.port.out.PostAudienceStore;
import com.aresa.domain.PostAudience;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class PostAudiencePersistenceAdapter implements PostAudienceStore {
    private final PostAudienceRepository audiences;

    @Override
    @Transactional(readOnly = true)
    public Optional<PostAudience> findByPostId(String postId) {
        return audiences.findByPostId(postId).map(PersistenceMapper::toDomain);
    }

    @Override
    public PostAudience save(PostAudience audience) {
        return PersistenceMapper.toDomain(audiences.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(audience)))));
    }

    @Override
    public void deleteByPostId(String postId) {
        audiences.deleteByPostId(postId);
    }
}
