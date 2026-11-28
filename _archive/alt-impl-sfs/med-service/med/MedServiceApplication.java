package com.aresa.med;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MedServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MedServiceApplication.class, args);
    }
}
