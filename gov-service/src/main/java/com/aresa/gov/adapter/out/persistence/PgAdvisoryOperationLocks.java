package com.aresa.gov.adapter.out.persistence;

import org.springframework.stereotype.Component;

import com.aresa.gov.application.port.out.OperationLocks;

import jakarta.persistence.EntityManager;

/** Hiện thực khóa bằng advisory lock của PostgreSQL, tự nhả khi giao dịch kết thúc. */
@Component
class PgAdvisoryOperationLocks implements OperationLocks {

    private final EntityManager entityManager;

    PgAdvisoryOperationLocks(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void acquire(String key) {
        entityManager
                .createNativeQuery("select 1 from (select pg_advisory_xact_lock(hashtext(:key))) t")
                .setParameter("key", key)
                .getSingleResult();
    }
}
