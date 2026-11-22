package com.example.oidcbff;

import com.example.oidcbff.config.BffProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(BffProperties.class)
public class OidcBffDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(OidcBffDemoApplication.class, args);
    }
}
