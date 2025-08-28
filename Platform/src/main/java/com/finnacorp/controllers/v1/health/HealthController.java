/*
 * Copyright © 2025 TheFinnaCompany Ltd. All rights reserved.
 * This file is proprietary and confidential. By accessing, using, or modifying this file, you agree to the following:
 * 1. All intellectual property rights are owned exclusively by TheFinnaCompany Ltd.
 * 2. This file is intended solely for internal use within TheFinnaCompany Ltd.
 *    Unauthorized distribution, modification, or external use is strictly prohibited.
 * 3. All contributions (code, documentation, etc.) become the sole property of TheFinnaCompany Ltd.
 * 4. Internal confidentiality and non-disclosure agreements fully apply to this file.
 * 5. Any unauthorized use or disclosure may result in legal consequences.
 * For questions or policy clarifications, contact: engineering@finnacloud.com
 */

package com.finnacorp.controllers.v1.health;

import com.finnacorp.MainPlatform;
import com.finnacorp.controllers.common.SimpleApiResponse;
import lombok.Data;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/v1/health")
public class HealthController {

    private final RedisTemplate<String, Object> redisTemplate;

    public HealthController(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public ResponseEntity<SimpleApiResponse<HealthResponse>> health() {
        HealthResponse healthResponse = HealthResponse.builder()
                .status("UP")
                .timestamp(Instant.now())
                .version(MainPlatform.buildVersion)
                .environment(MainPlatform.isProduction ? "production" : "development")
                .application("Veral Platform")
                .build();

        return ResponseEntity.ok(SimpleApiResponse.success(healthResponse));
    }

    @GetMapping("/detailed")
    public ResponseEntity<SimpleApiResponse<DetailedHealthResponse>> detailedHealth() {
        Map<String, ComponentHealth> components = new HashMap<>();
        
        // Database health
        boolean dbHealthy = checkDatabaseHealth();
        components.put("database", ComponentHealth.builder()
                .status(dbHealthy ? "UP" : "DOWN")
                .timestamp(Instant.now())
                .build());

        // Redis health
        boolean redisHealthy = checkRedisHealth();
        components.put("redis", ComponentHealth.builder()
                .status(redisHealthy ? "UP" : "DOWN")
                .timestamp(Instant.now())
                .build());

        // Overall status
        boolean overallHealthy = dbHealthy && redisHealthy;
        
        DetailedHealthResponse response = DetailedHealthResponse.builder()
                .status(overallHealthy ? "UP" : "DOWN")
                .timestamp(Instant.now())
                .version(MainPlatform.buildVersion)
                .environment(MainPlatform.isProduction ? "production" : "development")
                .application("Veral Platform")
                .components(components)
                .build();

        return ResponseEntity.ok(SimpleApiResponse.success(response));
    }

    @GetMapping("/ready")
    public ResponseEntity<SimpleApiResponse<Map<String, String>>> readiness() {
        boolean isReady = checkDatabaseHealth() && checkRedisHealth();
        
        if (isReady) {
            return ResponseEntity.ok(SimpleApiResponse.success(Map.of("status", "ready")));
        } else {
            return ResponseEntity.status(503)
                    .body(SimpleApiResponse.error("Application not ready", "not_ready", 503));
        }
    }

    @GetMapping("/live")
    public ResponseEntity<SimpleApiResponse<Map<String, String>>> liveness() {
        return ResponseEntity.ok(SimpleApiResponse.success(Map.of("status", "alive")));
    }

    private boolean checkDatabaseHealth() {
        try {
            return MainPlatform.mainDatabase != null && MainPlatform.isRunning;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean checkRedisHealth() {
        try {
            redisTemplate.opsForValue().get("health-check");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Data
    @lombok.Builder
    public static class HealthResponse {
        private String status;
        private Instant timestamp;
        private String version;
        private String environment;
        private String application;
    }

    @Data
    @lombok.Builder
    public static class DetailedHealthResponse {
        private String status;
        private Instant timestamp;
        private String version;
        private String environment;
        private String application;
        private Map<String, ComponentHealth> components;
    }

    @Data
    @lombok.Builder
    public static class ComponentHealth {
        private String status;
        private Instant timestamp;
    }
}
