package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.repository.ConnectionInvitationRepository;
import com.aresa.application.port.out.InvitationStore;
import com.aresa.domain.ConnectionInvitation;
import com.aresa.domain.InvitationStatus;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class InvitationPersistenceAdapter implements InvitationStore {
    private final ConnectionInvitationRepository repository;

    public InvitationPersistenceAdapter(ConnectionInvitationRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ConnectionInvitation> findFirstBySenderIdAndReceiverIdAndStatus(
            String senderId, String receiverId, InvitationStatus status) {
        return repository.findFirstBySenderIdAndReceiverIdAndStatus(senderId, receiverId, status)
                .map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public List<ConnectionInvitation> findByReceiverIdAndStatusOrderByCreatedAtDesc(
            String receiverId, InvitationStatus status) {
        return repository.findByReceiverIdAndStatusOrderByCreatedAtDesc(receiverId, status)
                .stream().map(PersistenceEntityMapper::toDomain).toList();
    }

    @Override
    public List<ConnectionInvitation> findBySenderIdAndStatusOrderByCreatedAtDesc(
            String senderId, InvitationStatus status) {
        return repository.findBySenderIdAndStatusOrderByCreatedAtDesc(senderId, status)
                .stream().map(PersistenceEntityMapper::toDomain).toList();
    }

    @Override
    public long countBySenderIdAndStatus(String senderId, InvitationStatus status) {
        return repository.countBySenderIdAndStatus(senderId, status);
    }

    @Override
    public List<ConnectionInvitation> findBySenderIdOrderByCreatedAtDescIdDesc(String senderId) {
        return repository.findBySenderIdOrderByCreatedAtDescIdDesc(senderId)
                .stream().map(PersistenceEntityMapper::toDomain).toList();
    }

    @Override
    public List<ConnectionInvitation> findByReceiverIdOrderByCreatedAtDescIdDesc(String receiverId) {
        return repository.findByReceiverIdOrderByCreatedAtDescIdDesc(receiverId)
                .stream().map(PersistenceEntityMapper::toDomain).toList();
    }

    @Override
    public long countBetweenUsers(String userA, String userB, InvitationStatus status) {
        return repository.countBetweenUsers(userA, userB, status);
    }

    @Override
    public Optional<ConnectionInvitation> findInvitationById(String id) {
        return repository.findById(Objects.requireNonNull(id)).map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public ConnectionInvitation saveInvitation(ConnectionInvitation invitation) {
        return PersistenceEntityMapper.toDomain(repository.saveAndFlush(
                Objects.requireNonNull(
                        PersistenceEntityMapper.toEntity(Objects.requireNonNull(invitation)))));
    }
}
