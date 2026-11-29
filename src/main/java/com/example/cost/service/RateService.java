package com.example.cost.service;

import com.example.cost.entity.RateOverride;
import com.example.cost.repository.RateOverrideRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class RateService {

    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_]{1,64}");

    private final RateOverrideRepository repository;

    public RateService(RateOverrideRepository repository) {
        this.repository = repository;
    }

    /** All overrides as { regionKey: { field: value } }. */
    @Transactional(readOnly = true)
    public Map<String, Map<String, Double>> getOverrides() {
        Map<String, Map<String, Double>> result = new LinkedHashMap<>();
        for (RateOverride o : repository.findAll()) {
            result.computeIfAbsent(o.getRegionKey(), k -> new LinkedHashMap<>())
                    .put(o.getField(), o.getValue());
        }
        return result;
    }

    /** Replaces every stored override with the given map. */
    @Transactional
    public Map<String, Map<String, Double>> replaceOverrides(Map<String, Map<String, Double>> overrides) {
        List<RateOverride> rows = new ArrayList<>();
        if (overrides != null) {
            overrides.forEach((region, fields) -> {
                requireKey(region);
                if (fields == null) return;
                fields.forEach((field, value) -> {
                    requireKey(field);
                    if (value == null || value.isNaN() || value.isInfinite() || value < 0) {
                        throw new IllegalArgumentException("Invalid value for " + region + "." + field);
                    }
                    rows.add(new RateOverride(region, field, value));
                });
            });
        }
        repository.deleteAllInBatch();
        repository.flush();
        repository.saveAll(rows);
        return getOverrides();
    }

    @Transactional
    public void resetOverrides() {
        repository.deleteAllInBatch();
    }

    private static void requireKey(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid key: " + key);
        }
    }
}
