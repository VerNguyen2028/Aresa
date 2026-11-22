package com.aresa.rec.adapter.in.web;

import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/api/v1/health")
    public Map<String, String> health() { return Map.of("status", "UP", "service", "rec-service"); }

    @GetMapping("/api/v1/health/ready")
    public ResponseEntity<Map<String, String>> readiness() {
        try (var connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return ResponseEntity.ok(health());
            }
        } catch (SQLException unavailable) {
            // The public endpoint only reports whether the database is reachable.
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "DOWN", "service", "rec-service"));
    }
}

