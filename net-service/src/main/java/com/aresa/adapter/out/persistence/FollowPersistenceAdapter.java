package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.repository.FollowEdgeRepository;
import com.aresa.application.port.out.FollowStore;
import com.aresa.domain.FollowEdge;
import com.aresa.domain.TargetType;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class FollowPersistenceAdapter implements FollowStore {
    private final FollowEdgeRepository repository;

    public FollowPersistenceAdapter(FollowEdgeRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByFollowerIdAndTargetTypeAndTargetId(String followerId, TargetType targetType, String targetId) {
        return repository.existsByFollowerIdAndTargetTypeAndTargetId(followerId, targetType, targetId);
    }

    @Override
    public long countByTargetTypeAndTargetId(TargetType targetType, String targetId) {
        return repository.countByTargetTypeAndTargetId(targetType, targetId);
    }

    @Override
    public long countByFollowerIdAndTargetType(String followerId, TargetType targetType) {
        return repository.countByFollowerIdAndTargetType(followerId, targetType);
    }

    @Override
    public Optional<FollowEdge> findByFollowerIdAndTargetTypeAndTargetId(
            String followerId, TargetType targetType, String targetId) {
        return repository.findByFollowerIdAndTargetTypeAndTargetId(followerId, targetType, targetId)
                .map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public FollowEdge saveFollowEdge(FollowEdge edge) {
        return PersistenceEntityMapper.toDomain(repository.saveAndFlush(
                Objects.requireNonNull(PersistenceEntityMapper.toEntity(Objects.requireNonNull(edge)))));
    }

    @Override
    public void deleteFollowEdge(FollowEdge edge) {
        repository.delete(Objects.requireNonNull(
                PersistenceEntityMapper.toEntity(Objects.requireNonNull(edge))));
    }

    @Override
    public void flushFollowEdges() {
        repository.flush();
    }
}
