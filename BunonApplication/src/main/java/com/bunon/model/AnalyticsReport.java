package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** F19 - a saved snapshot of the income impact numbers, so an administrator can keep and compare past reports. */
@Entity
public class AnalyticsReport {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime generatedOn;
    private LocalDate periodFrom;
    private LocalDate periodTo;

    private int orderCount;
    private double totalSales;
    private double weaverEarnings;        // what weavers received through Bunon
    private double middlemanEstimate;     // what they would have received from a middleman
    private double extraEarned;           // the difference
    private double gainPercent;

    private String peakMonth;             // month with the most sales
    private String topProduct;            // best seller in the period

    @Column(length = 300)
    private String notes;

    @ManyToOne
    private User generatedBy;

    public AnalyticsReport() { }

    public AnalyticsReport(LocalDate periodFrom, LocalDate periodTo, int orderCount, double totalSales,
                           double weaverEarnings, double middlemanEstimate, double extraEarned, double gainPercent,
                           String peakMonth, String topProduct, String notes, User generatedBy) {
        this.generatedOn = LocalDateTime.now();
        this.periodFrom = periodFrom;
        this.periodTo = periodTo;
        this.orderCount = orderCount;
        this.totalSales = totalSales;
        this.weaverEarnings = weaverEarnings;
        this.middlemanEstimate = middlemanEstimate;
        this.extraEarned = extraEarned;
        this.gainPercent = gainPercent;
        this.peakMonth = peakMonth;
        this.topProduct = topProduct;
        this.notes = notes;
        this.generatedBy = generatedBy;
    }

    public Long getId() { return id; }
    public LocalDateTime getGeneratedOn() { return generatedOn; }
    public LocalDate getPeriodFrom() { return periodFrom; }
    public LocalDate getPeriodTo() { return periodTo; }
    public int getOrderCount() { return orderCount; }
    public double getTotalSales() { return totalSales; }
    public double getWeaverEarnings() { return weaverEarnings; }
    public double getMiddlemanEstimate() { return middlemanEstimate; }
    public double getExtraEarned() { return extraEarned; }
    public double getGainPercent() { return gainPercent; }
    public String getPeakMonth() { return peakMonth; }
    public String getTopProduct() { return topProduct; }
    public String getNotes() { return notes; }
    public User getGeneratedBy() { return generatedBy; }
}