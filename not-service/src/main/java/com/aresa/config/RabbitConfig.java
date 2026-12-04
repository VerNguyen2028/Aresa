package com.aresa.config;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topology RabbitMQ cho NOT (arc42 §8.9).
 * Mỗi subscriber queue riêng: not.*.v1 cạnh tranh giữa replica NOT; không dùng chung queue với AI/GOV.
 */
@Configuration
@ConditionalOnProperty(prefix = "app.notification", name = "rabbit-enabled", havingValue = "true")
public class RabbitConfig {

    public static final String DOMAIN_EXCHANGE = "domain.events.v1";
    public static final String NOT_QUEUE = "not.delivery.v1";
    public static final String NOT_SECURITY_QUEUE = "not.security.v1";

    @Bean
    public TopicExchange domainExchange() {
        return new TopicExchange(DOMAIN_EXCHANGE, true, false);
    }

    @Bean
    public Queue notQueue() {
        Map<String, Object> args = new HashMap<>();
        return new Queue(NOT_QUEUE, true, false, false, args);
    }

    @Bean
    public Queue notSecurityQueue() {
        return new Queue(NOT_SECURITY_QUEUE, true);
    }

    @Bean
    public Binding notBinding(TopicExchange domainExchange, Queue notQueue) {
        return BindingBuilder.bind(notQueue).to(domainExchange).with("#.v1");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
