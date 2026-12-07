package com.example.oidcbff.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "spring.data.redis.ssl.enabled", havingValue = "true")
public class RedisSslConfig {

    @Bean
    public LettuceClientConfigurationBuilderCustomizer redisSslClusterCustomizer() {
        // Azure Managed Redis OSSCluster returns shard IPs whose SANs only list *.redis.azure.net.
        return builder -> builder.useSsl().disablePeerVerification();
    }
}
