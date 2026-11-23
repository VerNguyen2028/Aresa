package com.aresa.adapter.out.persistence;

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
    public void refresh(Object entity) {
        entityManager.refresh(entity);
    }
}