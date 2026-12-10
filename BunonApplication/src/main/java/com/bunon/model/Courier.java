package com.bunon.model;

import jakarta.persistence.*;

/**
 * F18 - a courier company Bunon staff can send parcels with (e.g. Sundarban Courier Service, SA Paribahan).
 * Bunon does not connect to the courier's own system: staff type in the details, so this is just
 * the information the recommendation rules need.
 */
@Entity
public class Courier {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String name;

    /** Comma separated districts this courier serves well, or "ALL" for a nationwide network. */
    @Column(length = 500)
    private String coverage;

    private double baseFee;             // usual price of one parcel, in Taka
    private int standardDays;           // usual delivery time in days
    private int baselineOnTimePercent;  // used until Bunon has enough of its own delivery history
    private boolean active = true;

    public Courier() { }

    public Courier(String name, String coverage, double baseFee, int standardDays, int baselineOnTimePercent) {
        this.name = name;
        this.coverage = coverage;
        this.baseFee = baseFee;
        this.standardDays = standardDays;
        this.baselineOnTimePercent = baselineOnTimePercent;
    }

    /** True when the courier serves this district (case does not matter). */
    public boolean coversDistrict(String district) {
        if (coverage == null || district == null || district.isBlank()) {
            return false;
        }
        if ("ALL".equalsIgnoreCase(coverage.trim())) {
            return true;
        }
        for (String part : coverage.split(",")) {
            if (part.trim().equalsIgnoreCase(district.trim())) {
                return true;
            }
        }
        return false;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCoverage() { return coverage; }
    public double getBaseFee() { return baseFee; }
    public int getStandardDays() { return standardDays; }
    public int getBaselineOnTimePercent() { return baselineOnTimePercent; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
}