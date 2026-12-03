package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.DeliveryAttempt;
import com.aresa.core.port.out.DeliveryAttemptStore;

public interface DeliveryAttemptRepository extends JpaRepository<DeliveryAttempt, UUID>, DeliveryAttemptStore {
}
