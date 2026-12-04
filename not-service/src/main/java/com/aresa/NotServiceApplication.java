package com.aresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.aresa.adapter", "com.aresa.core.application",
        "com.aresa.config", "com.aresa.exception"})
@EntityScan("com.aresa.core.model")
@EnableJpaRepositories("com.aresa.adapter.outbound.persistence")
public class NotServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotServiceApplication.class, args);
    }

}
