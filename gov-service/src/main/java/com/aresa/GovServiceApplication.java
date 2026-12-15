package com.aresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.aresa.controller", "com.aresa.service",
        "com.aresa.exception", "com.aresa.config"})
@EntityScan("com.aresa.entity")
@EnableJpaRepositories("com.aresa.repository")
public class GovServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GovServiceApplication.class, args);
    }
}
