package com.aresa.adapter.out.persistence.repository;

import com.aresa.application.port.out.InvitationStore;

import java.util.List;
import java.util.Objects;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.adapter.out.persistence.entity.ConnectionInvitation;
import com.aresa.domain.InvitationStatus;

public interface ConnectionInvitationRepository
        extends JpaRepository<ConnectionInvitation, String>, InvitationStore {

    java.util.Optional<ConnectionInvitation> findFirstBySenderIdAndReceiverIdAndStatus(
        String senderId, String receiverId, InvitationStatus status);


    List<ConnectionInvitation>
    findByReceiverIdAndStatusOrderByCreatedAtDesc(
            String receiverId,
            InvitationStatus status
    );

    List<ConnectionInvitation>
    findBySenderIdAndStatusOrderByCreatedAtDesc(
            String senderId,
            InvitationStatus status
    );

    long countBySenderIdAndStatus(String senderId, InvitationStatus status);

    List<ConnectionInvitation> findBySenderIdOrderByCreatedAtDescIdDesc(String senderId);

    List<ConnectionInvitation> findByReceiverIdOrderByCreatedAtDescIdDesc(String receiverId);

    @Query("""
        SELECT COUNT(i)
        FROM ConnectionInvitation i
        WHERE i.status = :status
        AND (
            (i.senderId = :userA AND i.receiverId = :userB)
            OR
            (i.senderId = :userB AND i.receiverId = :userA)
        )
    """)
    long countBetweenUsers(
            @Param("userA") String userA,
            @Param("userB") String userB,
            @Param("status") InvitationStatus status
    );

    @Override default java.util.Optional<ConnectionInvitation> findInvitationById(String id) {
        return findById(Objects.requireNonNull(id));
    }

    @Override default ConnectionInvitation saveInvitation(ConnectionInvitation invitation) {
        return saveAndFlush(Objects.requireNonNull(invitation));
    }
}