package com.aresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"com.aresa.controller", "com.aresa.service",
        "com.aresa.exception", "com.aresa.config"})
@EntityScan("com.aresa.entity")
@EnableScheduling
@EnableJpaRepositories("com.aresa.repository")
public class GovServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GovServiceApplication.class, args);
    }
}
