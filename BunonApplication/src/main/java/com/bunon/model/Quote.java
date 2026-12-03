package com.bunon.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** F6: a weaver's offer for a custom request: a price per piece and the days needed. */
@Entity
public class Quote {

    public static final String SENT = "SENT";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String DECLINED = "DECLINED";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private CustomRequest request;

    @ManyToOne
    private Weaver weaver;

    private double unitPrice;
    private int estimatedDays;

    @Column(length = 500)
    private String message;

    private String status = SENT;
    private LocalDateTime sentOn;

    public Quote() { }

    public Quote(CustomRequest request, Weaver weaver, double unitPrice, int estimatedDays, String message) {
        this.request = request; this.weaver = weaver; this.sentOn = LocalDateTime.now();
        update(unitPrice, estimatedDays, message);
    }

    public void update(double unitPrice, int estimatedDays, String message) {
        this.unitPrice = unitPrice; this.estimatedDays = estimatedDays; this.message = message;
        this.sentOn = LocalDateTime.now();
    }

    public double getTotal() { return Fmt.round2(unitPrice * request.getQuantity()); }

    public LocalDate getDeliveryDate() { return sentOn.toLocalDate().plusDays(estimatedDays); }

    public boolean isLate() {
        return request.getRequiredBy() != null && getDeliveryDate().isAfter(request.getRequiredBy());
    }

    public boolean isOverBudget() { return getTotal() > request.getBudget(); }

    public String getStatusLabel() {
        return switch (status) {
            case ACCEPTED -> "Accepted";
            case DECLINED -> "Not chosen";
            default -> "Sent";
        };
    }

    public Long getId() { return id; }
    public CustomRequest getRequest() { return request; }
    public Weaver getWeaver() { return weaver; }
    public double getUnitPrice() { return unitPrice; }
    public int getEstimatedDays() { return estimatedDays; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }           public void setStatus(String v) { this.status = v; }
    public LocalDateTime getSentOn() { return sentOn; }
}
