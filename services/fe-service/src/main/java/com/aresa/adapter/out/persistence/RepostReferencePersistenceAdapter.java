package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.repository.RepostReferenceRepository;
import com.aresa.application.port.out.RepostReferenceStore;
import com.aresa.domain.RepostReference;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional
public class RepostReferencePersistenceAdapter implements RepostReferenceStore {
    private final RepostReferenceRepository repostReferences;

    @Override
    @Transactional(readOnly = true)
    public Optional<RepostReference> findByRepostPostId(String repostPostId) {
        return repostReferences.findByRepostPostId(repostPostId).map(PersistenceMapper::toDomain);
    }

    @Override
    public RepostReference save(RepostReference reference) {
        return PersistenceMapper.toDomain(
                repostReferences.saveAndFlush(
                        Objects.requireNonNull(PersistenceMapper.toEntity(Objects.requireNonNull(reference)))));
    }
}
