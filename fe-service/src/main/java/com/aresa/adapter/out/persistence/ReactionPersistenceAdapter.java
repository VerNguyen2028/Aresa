package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.ReactionRepository;
import com.aresa.application.port.out.ReactionStore;
import com.aresa.domain.Reaction;
import com.aresa.domain.ReactionType;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class ReactionPersistenceAdapter implements ReactionStore {
    private final ReactionRepository reactions;

    @Override
    @Transactional(readOnly = true)
    public Optional<Reaction> findByPostIdAndUserId(String postId, String userId) {
        return reactions.findByPostIdAndUserId(postId, userId).map(PersistenceMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByPostIdAndReactionType(String postId, ReactionType reactionType) {
        return reactions.countByPostIdAndReactionType(postId, reactionType);
    }

    @Override
    public Reaction saveAndFlush(Reaction reaction) {
        return PersistenceMapper.toDomain(reactions.saveAndFlush(
                Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(reaction)))));
    }

    @Override
    public void delete(Reaction reaction) {
        reactions.delete(Objects.requireNonNull(
                PersistenceMapper.toEntity(Objects.requireNonNull(reaction))));
    }
}
