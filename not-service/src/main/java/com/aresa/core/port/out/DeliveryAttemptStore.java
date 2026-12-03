package com.aresa.core.port.out;

import java.util.List;
import java.util.UUID;

import com.aresa.core.model.DeliveryAttempt;

public interface DeliveryAttemptStore {

    <S extends DeliveryAttempt> S save(S entity);

    List<DeliveryAttempt> findByNotificationIdOrderByAttemptNoDesc(UUID notificationId);
}
