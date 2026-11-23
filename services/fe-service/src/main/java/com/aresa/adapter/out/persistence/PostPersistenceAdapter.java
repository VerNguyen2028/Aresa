package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.PostRepository;
import com.aresa.application.port.out.PostStore;
import com.aresa.domain.Post;
import com.aresa.domain.PostState;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class PostPersistenceAdapter implements PostStore {
    private final PostRepository posts;

    @Override
    @Transactional(readOnly = true)
    public Optional<Post> findById(String id) {
        return posts.findById(Objects.requireNonNull(id)).map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Post> findAllById(Iterable<String> ids) {
        return posts.findAllById(Objects.requireNonNull(ids)).stream()
                .map(PersistenceMapper::toDomain).toList();
    }

    @Override
    public Post save(Post post) {
        return PersistenceMapper.toDomain(posts.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(post)))));
    }

    @Override
    public Post saveAndFlush(Post post) {
        return PersistenceMapper.toDomain(posts.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(post)))));
    }

    @Override
    public void delete(Post post) {
        posts.delete(Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(post))));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Post> findByAuthorIdAndClientOperationId(String authorId, String operationId) {
        return posts.findByAuthorIdAndClientOperationId(authorId, operationId)
                .map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Post> findByStateOrderByCreatedAtDesc(PostState state) {
        return posts.findByStateOrderByCreatedAtDesc(state).stream().map(PersistenceMapper::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Post> findFeedBatch(PostState state, LocalDateTime cursorAt, String cursorId, int limit) {
        return posts.findFeedBatch(state, cursorAt, cursorId, limit)
                .stream().map(PersistenceMapper::toDomain).toList();
    }
}
