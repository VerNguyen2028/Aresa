package com.aresa.adapter.out.persistence.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topology RabbitMQ (arc42 §8.9). Chỉ khai báo exchange dùng chung; relay outbox publish
 * envelope JSON nguyên bản nên không đăng ký MessageConverter chung ở đây.
 */
@Configuration
public class RabbitConfig {

    public static final String DOMAIN_EXCHANGE = "domain.events.v1";

    @Bean
    public TopicExchange domainExchange() {
        return new TopicExchange(DOMAIN_EXCHANGE, true, false);
    }
}
