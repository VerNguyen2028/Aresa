package com.aresa.rec.adapter.out.not;

import com.aresa.rec.application.port.out.InterviewEventDelivery;
import com.aresa.rec.application.port.out.InterviewEvents.Event;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient implements InterviewEventDelivery {
    private final RestClient client;
    private final String secret;

    public NotificationClient(@Value("${app.not.base-url}") String baseUrl,
                              @Value("${app.not.event-token}") String secret) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
        this.secret = secret;
    }

    @Override
    public void publish(Event event) {
        client.post().uri("/internal/notifications/ingest")
                .header("X-Service-Token", secret)
                .body(new NotificationPayload(event.id(), event.eventType(), event.recipientId(), event.resourceId(),
                        "INAPP", event.title(), event.reason()))
                .retrieve().toBodilessEntity();
    }

    private record NotificationPayload(UUID eventId, String eventType, UUID recipientId, UUID resourceId,
                                       String channel, String title, String reason) {}
}
