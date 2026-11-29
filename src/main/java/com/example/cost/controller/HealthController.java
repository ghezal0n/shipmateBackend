package com.example.cost.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public, lightweight health check used by the keep-alive ping
 * (.github/workflows/keep-alive.yml) so the free Render instance does not
 * go to sleep. It deliberately does not touch the database, so the pings
 * do not keep the Neon compute awake and use up its free hours.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
