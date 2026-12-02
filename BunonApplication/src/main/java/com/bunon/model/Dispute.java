package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** F20 - a complaint filed by a customer (quality, wrong order, delivery delay, payment). */
@Entity
public class Dispute {

    public static final String OPEN = "OPEN";
    public static final String UNDER_REVIEW = "UNDER_REVIEW";
    public static final String RESOLVED = "RESOLVED";

    public static final Map<String, String> CATEGORY_LABELS = new LinkedHashMap<>();
    static {
        CATEGORY_LABELS.put("QUALITY", "Quality problem");
        CATEGORY_LABELS.put("WRONG_ORDER", "Wrong order received");
        CATEGORY_LABELS.put("DELIVERY_DELAY", "Delivery delay");
        CATEGORY_LABELS.put("PAYMENT", "Payment disagreement");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String category;
    @Column(length = 1000) private String description;
    private String status = OPEN;
    private LocalDateTime filedOn;

    @ManyToOne private User customer;
    @ManyToOne private SubOrder subOrder;      // optional: the order the complaint is about

    @OneToOne(mappedBy = "dispute", cascade = CascadeType.ALL)
    private DisputeResolution resolution;      // empty until an administrator decides

    public Dispute() { }

    /** file(): a new complaint always starts as OPEN. */
    public Dispute(User customer, String category, String description, SubOrder subOrder) {
        this.customer = customer; this.category = category; this.description = description;
        this.subOrder = subOrder; this.filedOn = LocalDateTime.now();
    }

    public String getCategoryLabel() { return CATEGORY_LABELS.getOrDefault(category, category); }

    public String getStatusLabel() {
        return switch (status) {
            case OPEN -> "Open";
            case UNDER_REVIEW -> "Under review";
            case RESOLVED -> "Resolved";
            default -> status;
        };
    }

    public Long getId() { return id; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }            public void setStatus(String v) { this.status = v; }
    public LocalDateTime getFiledOn() { return filedOn; }
    public User getCustomer() { return customer; }
    public SubOrder getSubOrder() { return subOrder; }
    public DisputeResolution getResolution() { return resolution; }
    public void setResolution(DisputeResolution v) { this.resolution = v; }
}