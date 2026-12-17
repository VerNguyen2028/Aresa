package com.aresa.rec.adapter.in.scheduling;

import com.aresa.rec.application.port.out.InterviewEventDelivery;
import com.aresa.rec.application.port.out.InterviewEvents;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.not", name = "delivery-enabled", havingValue = "true")
public class InterviewEventScheduler {
    private static final Logger log = LoggerFactory.getLogger(InterviewEventScheduler.class);
    private final InterviewEvents events;
    private final InterviewEventDelivery delivery;

    public InterviewEventScheduler(InterviewEvents events, InterviewEventDelivery delivery) {
        this.events = events;
        this.delivery = delivery;
    }

    @Scheduled(fixedDelay = 2000)
    public void dispatch() {
        for (var event : events.pending(100, Instant.now())) {
            try {
                delivery.publish(event);
                events.delivered(event.id(), Instant.now());
            } catch (RuntimeException failure) {
                events.defer(event.id(), Instant.now().plusSeconds(15));
                log.warn("Interview event {} remains queued for NOT ({})", event.id(), failure.getClass().getSimpleName());
                break;
            }
        }
    }
}
