package com.aresa.feed.adapter.out.amqp;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class FeedEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(FeedEventPublisher.class);
    private static final String EXCHANGE = "domain.events.v1";

    private final ConnectionFactory factory;
    private final boolean enabled;
    private final JsonMapper mapper;

    public FeedEventPublisher(
            @Value("${app.rabbit.host:localhost}") String host,
            @Value("${app.rabbit.port:5672}") int port,
            @Value("${app.rabbit.username:guest}") String username,
            @Value("${app.rabbit.password:guest}") String password,
            @Value("${app.rabbit.enabled:true}") boolean enabled,
            JsonMapper mapper) {
        this.enabled = enabled;
        this.mapper = mapper;
        this.factory = new ConnectionFactory();
        this.factory.setHost(host != null && !host.isBlank() ? host : "localhost");
        this.factory.setPort(port);
        this.factory.setUsername(username != null && !username.isBlank() ? username : "guest");
        this.factory.setPassword(password != null && !password.isBlank() ? password : "guest");
        this.factory.setConnectionTimeout(2000);
        this.factory.setHandshakeTimeout(2000);
    }

    public void publish(UUID eventId, String routingKey, String eventType, UUID recipientId, UUID resourceId, String title) {
        if (!enabled || recipientId == null) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", (eventId != null ? eventId : UUID.randomUUID()).toString());
        body.put("eventType", eventType);
        body.put("recipientId", recipientId.toString());
        if (resourceId != null) {
            body.put("resourceId", resourceId.toString());
        }
        body.put("channel", "INAPP");
        body.put("title", title);

        try (Connection conn = factory.newConnection(); Channel ch = conn.createChannel()) {
            ch.exchangeDeclare(EXCHANGE, BuiltinExchangeType.TOPIC, true);
            byte[] bytes = mapper.writeValueAsString(body).getBytes(StandardCharsets.UTF_8);
            AMQP.BasicProperties props = new AMQP.BasicProperties.Builder()
                    .contentType("application/json")
                    .deliveryMode(2)
                    .build();
            ch.basicPublish(EXCHANGE, routingKey, props, bytes);
        } catch (Exception ex) {
            log.warn("Could not publish feed event {} to RabbitMQ: {}", eventType, ex.getMessage());
        }
    }
}
