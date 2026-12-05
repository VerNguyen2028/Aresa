package com.aresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EntityScan("com.aresa.core.model")
@EnableJpaRepositories("com.aresa.adapter.outbound.persistence")
@ComponentScan(basePackages = "com.aresa", excludeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX,
        pattern = {"com\\.aresa\\.(controller|service)\\..*", "com\\.aresa\\.config\\.MessagingSocketHandler"}))
public class MsgServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsgServiceApplication.class, args);
    }

}
