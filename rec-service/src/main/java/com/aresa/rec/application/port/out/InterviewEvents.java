package com.aresa.rec.application.port.out;

import com.aresa.rec.application.dto.InterviewInvitation;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewEvents {
    record SentInvitation(Instant sentAt, InterviewInvitation invitation) {}
    record StoredInvitation(SentInvitation metadata, byte[] bytes) {}
    record CandidateInvitation(UUID applicationId, String jobTitle, String companyName, SentInvitation metadata) {}
    record Letter(String filename, byte[] bytes) {}
    record Event(UUID id, UUID recipientId, UUID resourceId, String eventType, String title) {}

    void recordSelection(UUID applicationId, UUID recruiterId, Instant now);
    Optional<UUID> recruiterForInterview(UUID applicationId);
    Optional<SentInvitation> latestInvitation(UUID applicationId);
    Optional<StoredInvitation> findSent(UUID applicationId, UUID key);
    SentInvitation sendInvitation(UUID applicationId, UUID key, UUID senderId, InterviewInvitation invitation,
                                  byte[] bytes, Instant now);
    Optional<CandidateInvitation> candidateInvitation(UUID candidateId, UUID eventId);
    Optional<Letter> candidateLetter(UUID candidateId, UUID eventId);
    List<Event> pending(int limit, Instant now);
    void delivered(UUID eventId, Instant now);
    void defer(UUID eventId, Instant retryAt);
}
