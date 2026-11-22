package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Notification;
import com.aresa.core.port.out.NotificationStore;

public interface NotificationRepository extends JpaRepository<Notification, UUID>, NotificationStore {
}
