package com.wildbite.controller;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Health check endpoint that verifies both the Spring Boot application
 * and the MySQL database connection.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "Smart WildBite");
        body.put("timestamp", Instant.now().toString());

        Map<String, Object> dbInfo = new LinkedHashMap<>();
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2);
            DatabaseMetaData metaData = connection.getMetaData();
            dbInfo.put("status", valid ? "CONNECTED" : "INVALID");
            dbInfo.put("database", connection.getCatalog());
            dbInfo.put("product", metaData.getDatabaseProductName());
            dbInfo.put("version", metaData.getDatabaseProductVersion());

            body.put("status", valid ? "UP" : "DOWN");
            body.put("database", dbInfo);
            return valid
                    ? ResponseEntity.ok(body)
                    : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        } catch (SQLException ex) {
            dbInfo.put("status", "DISCONNECTED");
            dbInfo.put("error", ex.getMessage());
            body.put("status", "DOWN");
            body.put("database", dbInfo);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }
}
