package com.aresa.rec;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RecServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecServiceApplication.class, args);
    }
}

