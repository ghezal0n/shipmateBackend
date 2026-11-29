package com.example.cost.entity;

import jakarta.persistence.*;

/**
 * One admin override of a fixed rate, e.g. (antwerp, thcOrigin) = 210.0.
 * Fields with no row fall back to the frontend's DEFAULT_RATES.
 */
@Entity
@Table(name = "rate_overrides",
        uniqueConstraints = @UniqueConstraint(columnNames = {"region_key", "field"}))
public class RateOverride {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "region_key", nullable = false, length = 64)
    private String regionKey;

    @Column(name = "field", nullable = false, length = 64)
    private String field;

    @Column(name = "rate_value", nullable = false)
    private Double value;

    public RateOverride() {}

    public RateOverride(String regionKey, String field, Double value) {
        this.regionKey = regionKey;
        this.field = field;
        this.value = value;
    }

    public Long getId() { return id; }
    public String getRegionKey() { return regionKey; }
    public String getField() { return field; }
    public Double getValue() { return value; }
    public void setValue(Double value) { this.value = value; }
}
