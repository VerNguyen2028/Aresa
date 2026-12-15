package com.aresa.rec.adapter.out.not;

import com.aresa.rec.application.port.out.InterviewEventDelivery;
import com.aresa.rec.application.port.out.InterviewEvents.Event;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NotificationClient implements InterviewEventDelivery {
    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);
    private static final String EXCHANGE = "domain.events.v1";

    private final RestClient client;
    private final String secret;
    private final ConnectionFactory rabbitFactory;
    private final boolean rabbitEnabled;
    private final JsonMapper mapper;

    public NotificationClient(String baseUrl, String secret) {
        this(baseUrl, secret, "localhost", 5672, "guest", "guest", false, JsonMapper.builder().build());
    }

    @Autowired
    public NotificationClient(@Value("${app.not.base-url}") String baseUrl,
                              @Value("${app.not.event-token}") String secret,
                              @Value("${SPRING_RABBITMQ_HOST:localhost}") String rabbitHost,
                              @Value("${SPRING_RABBITMQ_PORT:5672}") int rabbitPort,
                              @Value("${SPRING_RABBITMQ_USERNAME:guest}") String rabbitUser,
                              @Value("${SPRING_RABBITMQ_PASSWORD:guest}") String rabbitPassword,
                              @Value("${REC_RABBIT_ENABLED:true}") boolean rabbitEnabled,
                              JsonMapper mapper) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(Duration.ofSeconds(3));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
        this.secret = secret;
        this.rabbitEnabled = rabbitEnabled;
        this.mapper = mapper != null ? mapper : JsonMapper.builder().build();
        this.rabbitFactory = new ConnectionFactory();
        this.rabbitFactory.setHost(rabbitHost != null && !rabbitHost.isBlank() ? rabbitHost : "localhost");
        this.rabbitFactory.setPort(rabbitPort);
        this.rabbitFactory.setUsername(rabbitUser != null && !rabbitUser.isBlank() ? rabbitUser : "guest");
        this.rabbitFactory.setPassword(rabbitPassword != null && !rabbitPassword.isBlank() ? rabbitPassword : "guest");
        this.rabbitFactory.setConnectionTimeout(2000);
        this.rabbitFactory.setHandshakeTimeout(2000);
    }

    @Override
    public void publish(Event event) {
        if (rabbitEnabled && publishToRabbit("recruitment.notification.v1", event.id(), event.eventType(),
                event.recipientId(), event.resourceId(), event.title())) {
            return;
        }
        postHttp(event.id(), event.eventType(), event.recipientId(), event.resourceId(), event.title());
    }

    @Override
    public void publishAsyncBestEffort(UUID recipientId, UUID resourceId, String eventType, String title) {
        if (recipientId == null) {
            return;
        }
        UUID eventId = UUID.randomUUID();
        if (rabbitEnabled && publishToRabbit("recruitment.notification.v1", eventId, eventType, recipientId, resourceId, title)) {
            return;
        }
        try {
            if (secret != null && secret.length() >= 32) {
                postHttp(eventId, eventType, recipientId, resourceId, title);
            }
        } catch (RuntimeException ex) {
            log.warn("Best-effort notification delivery skipped for {}: {}", eventType, ex.getMessage());
        }
    }

    private boolean publishToRabbit(String routingKey, UUID eventId, String eventType,
                                    UUID recipientId, UUID resourceId, String title) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", (eventId != null ? eventId : UUID.randomUUID()).toString());
        payload.put("eventType", eventType);
        payload.put("recipientId", recipientId.toString());
        if (resourceId != null) {
            payload.put("resourceId", resourceId.toString());
        }
        payload.put("channel", "INAPP");
        payload.put("title", title);

        try (Connection conn = rabbitFactory.newConnection(); Channel ch = conn.createChannel()) {
            ch.exchangeDeclare(EXCHANGE, BuiltinExchangeType.TOPIC, true);
            byte[] bytes = mapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8);
            AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                    .contentType("application/json")
                    .deliveryMode(2)
                    .build();
            ch.basicPublish(EXCHANGE, routingKey, props, bytes);
            return true;
        } catch (Exception ex) {
            log.warn("Could not publish recruitment event {} via RabbitMQ: {}", eventType, ex.getMessage());
            return false;
        }
    }

    private void postHttp(UUID eventId, String eventType, UUID recipientId, UUID resourceId, String title) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("eventType", eventType);
        body.put("recipientId", recipientId);
        body.put("resourceId", resourceId);
        body.put("channel", "INAPP");
        body.put("title", title);
        client.post().uri("/internal/notifications/ingest")
                .header("X-Service-Token", secret)
                .body(body)
                .retrieve().toBodilessEntity();
    }
}
