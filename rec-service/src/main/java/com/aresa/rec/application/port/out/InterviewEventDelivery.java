package com.aresa.rec.application.port.out;

import com.aresa.rec.application.port.out.InterviewEvents.Event;
import java.util.UUID;

public interface InterviewEventDelivery {
    void publish(Event event);

    default void publishAsyncBestEffort(UUID recipientId, UUID resourceId, String eventType, String title) {}
}
