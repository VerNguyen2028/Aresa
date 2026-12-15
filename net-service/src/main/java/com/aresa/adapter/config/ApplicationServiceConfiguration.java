package com.aresa.adapter.config;

import com.aresa.application.port.out.*;
import com.aresa.application.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationServiceConfiguration {
    @Bean
    ConnectionService connectionService(ConnectionStore connections, InvitationPairLockPort pairLock,
                                        PersistenceContextPort persistenceContext) {
        return new ConnectionService(connections, pairLock, persistenceContext);
    }

    @Bean
    FollowService followService(FollowStore follows, BlockStore blocks, InvitationPairLockPort pairLock, OutboxWriter outbox) {
        return new FollowService(follows, blocks, pairLock, outbox);
    }

    @Bean
    InvitationService invitationService(InvitationStore invitations, ConnectionStore connections,
            BlockStore blocks, InvitationPairLockPort pairLock, OutboxWriter outbox,
            PersistenceContextPort persistenceContext,
            @Value("${app.invitation.max-pending-sent:0}") int maxPendingSent) {
        InvitationService service = new InvitationService(
                invitations, connections, blocks, pairLock, outbox, persistenceContext);
        service.setMaxPendingSent(maxPendingSent);
        return service;
    }

    @Bean
    NetworkQueryService networkQueryService(ConnectionStore connections, FollowStore follows,
            InvitationStore invitations, BlockStore blocks, InvitationPairLockPort pairLock) {
        return new NetworkQueryService(connections, follows, invitations, blocks, pairLock);
    }

    @Bean
    SuggestionService suggestionService(ConnectionStore connections, BlockStore blocks,
            InvitationStore invitations, HiddenSuggestionStore hidden) {
        return new SuggestionService(connections, blocks, invitations, hidden);
    }

    @Bean
    IdempotencyService idempotencyService(IdempotencyStore records, ObjectMapper mapper) {
        return new IdempotencyService(records, mapper);
    }

    @Bean
    OutboxWriter outboxWriter(OutboxStore events, ObjectMapper mapper) {
        return new OutboxWriter(events, mapper);
    }
}
