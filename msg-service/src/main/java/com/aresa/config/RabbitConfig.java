package com.aresa.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topology RabbitMQ cho MSG (arc42 §8.9).
 * MSG publish MessageAccepted/HandoffRequested; nhận BotReplyProposed từ AI qua queue riêng.
 * Không để MSG dùng chung queue với NOT/AI.
 */
@Configuration
@ConditionalOnProperty(name = "MSG_RABBIT_ENABLED", havingValue = "true")
public class RabbitConfig {

    public static final String DOMAIN_EXCHANGE = "domain.events.v1";
    public static final String MSG_QUEUE = "msg.delivery.v1";
    public static final String AI_BOT_QUEUE = "msg.bot-reply.v1";

    @Bean
    public TopicExchange domainExchange() {
        return new TopicExchange(DOMAIN_EXCHANGE, true, false);
    }

    @Bean
    public Queue msgQueue() {
        return new Queue(MSG_QUEUE, true);
    }

    @Bean
    public Queue aiBotQueue() {
        return new Queue(AI_BOT_QUEUE, true);
    }

    @Bean
    public Binding msgBinding(TopicExchange domainExchange, Queue msgQueue) {
        return BindingBuilder.bind(msgQueue).to(domainExchange).with("messaging.*.v1");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
