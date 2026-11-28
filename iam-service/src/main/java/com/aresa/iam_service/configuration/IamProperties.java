package com.aresa.iam_service.configuration;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Component
public class IamProperties {
    private final Environment environment;
    
    public IamProperties(Environment environment) {
        this.environment = environment;
    }

    public String get(String key, String fallback) {
        return environment.getProperty(prefix(key), fallback);
    }

    public boolean flag(String key, boolean fallback) {
        return environment.getProperty(prefix(key), Boolean.class, fallback);
    }

    public int number(String key, int fallback) {
        return environment.getProperty(prefix(key), Integer.class, fallback);
    }

    public Duration duration(String key, Duration fallback) {
        return environment.getProperty(prefix(key), Duration.class, fallback);
    }

    public List<String> list(String key) {
        return Arrays.stream(get(key, "").split(",")).map(String::trim).filter(
            s -> !s.isBlank()).toList();
    }

    private String prefix(String key) {
        return key.startsWith("iam.") ? key : "iam." + key;
    }
}
