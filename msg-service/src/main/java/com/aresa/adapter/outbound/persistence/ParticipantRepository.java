package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aresa.core.model.Participant;
import com.aresa.core.port.out.ParticipantStore;

public interface ParticipantRepository extends JpaRepository<Participant, UUID>, ParticipantStore {

    @Override
    @Modifying
    @Query("""
            update Participant p set p.lastReadSeq = :sequence
            where p.conversationId = :conversationId and p.accountId = :accountId
                and p.lastReadSeq < :sequence
            """)
    int advanceReadSequence(@Param("conversationId") UUID conversationId, @Param("accountId") UUID accountId,
                            @Param("sequence") long sequence);

}
