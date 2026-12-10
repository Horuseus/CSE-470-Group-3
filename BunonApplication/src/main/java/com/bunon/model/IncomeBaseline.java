package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * F19 - the "what would a middleman (mohajan) have paid?" assumption for one region.
 * There is no official figure, so an administrator sets the share of the selling price the middleman keeps
 * (for example 30 means the weaver would only have received 70% of the price).
 * The district "ALL" is the default used where a region has no value of its own.
 */
@Entity
public class IncomeBaseline {

    public static final String DEFAULT_DISTRICT = "ALL";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String district;

    private double middlemanMarginPercent;
    private LocalDate updatedOn;

    @ManyToOne
    private User updatedBy;

    public IncomeBaseline() { }

    public IncomeBaseline(String district, double middlemanMarginPercent, User updatedBy) {
        this.district = district;
        update(middlemanMarginPercent, updatedBy);
    }

    public void update(double middlemanMarginPercent, User updatedBy) {
        this.middlemanMarginPercent = middlemanMarginPercent;
        this.updatedBy = updatedBy;
        this.updatedOn = LocalDate.now();
    }

    public boolean isDefaultRegion() { return DEFAULT_DISTRICT.equals(district); }

    public Long getId() { return id; }
    public String getDistrict() { return district; }
    public double getMiddlemanMarginPercent() { return middlemanMarginPercent; }
    public LocalDate getUpdatedOn() { return updatedOn; }
    public User getUpdatedBy() { return updatedBy; }
}