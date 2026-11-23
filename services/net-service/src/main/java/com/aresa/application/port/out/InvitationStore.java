package com.aresa.application.port.out;

import com.aresa.adapter.out.persistence.entity.ConnectionInvitation;
import com.aresa.domain.InvitationStatus;
import java.util.List;
import java.util.Optional;

public interface InvitationStore {
    Optional<ConnectionInvitation> findFirstBySenderIdAndReceiverIdAndStatus(String senderId, String receiverId, InvitationStatus status);
    List<ConnectionInvitation> findByReceiverIdAndStatusOrderByCreatedAtDesc(String receiverId, InvitationStatus status);
    List<ConnectionInvitation> findBySenderIdAndStatusOrderByCreatedAtDesc(String senderId, InvitationStatus status);
    long countBySenderIdAndStatus(String senderId, InvitationStatus status);
    List<ConnectionInvitation> findBySenderIdOrderByCreatedAtDescIdDesc(String senderId);
    List<ConnectionInvitation> findByReceiverIdOrderByCreatedAtDescIdDesc(String receiverId);
    long countBetweenUsers(String userA, String userB, InvitationStatus status);
    Optional<ConnectionInvitation> findInvitationById(String id);
    ConnectionInvitation saveInvitation(ConnectionInvitation invitation);
}