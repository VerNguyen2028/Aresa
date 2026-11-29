package com.aresa.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topology RabbitMQ cho FE (arc42 §8.9, Contract E09/E10).
 * FE có queue riêng, không dùng chung với NOT/AI. Relay outbox publish envelope JSON nguyên bản
 * nên không đăng ký MessageConverter chung ở đây.
 */
@Configuration
public class RabbitConfig {

    public static final String DOMAIN_EXCHANGE = "domain.events.v1";
    public static final String FE_QUEUE = "fe.events.v1";
    public static final String ROUTE_CONNECTION_ACCEPTED = "network.connection.accepted.v1";
    public static final String ROUTE_POST_REMOVED = "feed.post.removed.v1";

    @Bean
    public TopicExchange domainExchange() {
        return new TopicExchange(DOMAIN_EXCHANGE, true, false);
    }

    @Bean
    public Queue feQueue() {
        return new Queue(FE_QUEUE, true);
    }

    @Bean
    public Binding feConnectionAcceptedBinding(TopicExchange domainExchange, Queue feQueue) {
        return BindingBuilder.bind(feQueue).to(domainExchange).with(ROUTE_CONNECTION_ACCEPTED);
    }

    @Bean
    public Binding fePostRemovedBinding(TopicExchange domainExchange, Queue feQueue) {
        return BindingBuilder.bind(feQueue).to(domainExchange).with(ROUTE_POST_REMOVED);
    }
}
