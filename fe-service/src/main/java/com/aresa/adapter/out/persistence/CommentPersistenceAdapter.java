package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.CommentRepository;
import com.aresa.application.port.out.CommentStore;
import com.aresa.domain.Comment;
import com.aresa.domain.CommentState;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class CommentPersistenceAdapter implements CommentStore {
    private final CommentRepository comments;

    @Override
    @Transactional(readOnly = true)
    public Optional<Comment> findById(String id) {
        return comments.findById(Objects.requireNonNull(id)).map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Comment> findByAuthorIdAndClientOperationId(String authorId, String operationId) {
        return comments.findByAuthorIdAndClientOperationId(authorId, operationId)
                .map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Comment> findByPostIdAndStateOrderByCreatedAtAsc(String postId, CommentState state) {
        return comments.findByPostIdAndStateOrderByCreatedAtAsc(postId, state)
                .stream().map(PersistenceMapper::toDomain).toList();
    }

    @Override
    public Comment save(Comment comment) {
        return PersistenceMapper.toDomain(comments.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(comment)))));
    }
}
