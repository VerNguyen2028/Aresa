package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.entity.ConnectionInvitation;
import com.aresa.application.port.out.PersistenceContextPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

@Component
public class JpaPersistenceContextAdapter implements PersistenceContextPort {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void clear() {
        entityManager.clear();
    }

    @Override
    public void refresh(com.aresa.domain.ConnectionInvitation invitation) {
        var entity = entityManager.find(
                ConnectionInvitation.class,
                invitation.getId());
        entityManager.refresh(entity);
        var refreshed = PersistenceEntityMapper.toDomain(entity);
        invitation.setId(refreshed.getId());
        invitation.setSenderId(refreshed.getSenderId());
        invitation.setReceiverId(refreshed.getReceiverId());
        invitation.setPairLowId(refreshed.getPairLowId());
        invitation.setPairHighId(refreshed.getPairHighId());
        invitation.setMessage(refreshed.getMessage());
        invitation.setStatus(refreshed.getStatus());
        invitation.setVersion(refreshed.getVersion());
        invitation.setCreatedAt(refreshed.getCreatedAt());
        invitation.setUpdatedAt(refreshed.getUpdatedAt());
    }
}