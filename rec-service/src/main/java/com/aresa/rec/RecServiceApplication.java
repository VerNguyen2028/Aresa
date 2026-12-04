package com.aresa.rec;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@OpenAPIDefinition(info = @Info(title = "Aresa Recruitment API", version = "v1",
        description = "Tin tuyển dụng, hồ sơ ứng tuyển, CV và thư mời phỏng vấn."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication
@EnableScheduling
public class RecServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecServiceApplication.class, args);
    }
}

