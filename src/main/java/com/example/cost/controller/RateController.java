package com.example.cost.controller;

import com.example.cost.service.RateService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Shared fixed-rate overrides.
 * GET: public (no account needed). PUT / DELETE: ADMIN only (checked from the DB role).
 */
@RestController
@RequestMapping("/api/rates")
public class RateController {

    private final RateService rateService;

    public RateController(RateService rateService) {
        this.rateService = rateService;
    }

    @GetMapping
    public Map<String, Map<String, Double>> getRates() {
        return rateService.getOverrides();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> saveRates(@RequestBody Map<String, Map<String, Double>> overrides) {
        try {
            return ResponseEntity.ok(rateService.replaceOverrides(overrides));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> resetRates() {
        rateService.resetOverrides();
        return ResponseEntity.noContent().build();
    }
}
